package com.lazydevs.gravel.core.voice

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.annotation.RequiresApi
import io.rebble.libpebblecommon.voice.AudioFrameDecoder
import io.rebble.libpebblecommon.voice.PEBBLE_FW_TRANSCRIPTION_TIMEOUT
import io.rebble.libpebblecommon.voice.SpeexAudioFrameDecoder
import io.rebble.libpebblecommon.voice.TranscriptionProvider
import io.rebble.libpebblecommon.voice.TranscriptionResult
import io.rebble.libpebblecommon.voice.TranscriptionWord
import io.rebble.libpebblecommon.voice.VoiceEncoderInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

/**
 * Watch dictation through Android's *system* speech recognizer (Android 13+): the watch's encoded
 * audio is decoded to PCM and fed to [SpeechRecognizer] via [RecognizerIntent.EXTRA_AUDIO_SOURCE].
 *
 * App-agnostic by construction: whichever recognition service the user has set as the phone's
 * default (Google, an on-device Whisper app, ...) does the work, so a client app can provide the
 * recognizer without this bridge knowing about it. Same approach as microPebble.
 *
 * Error cases are reported *as the transcript* (as microPebble does) so the user sees the reason on
 * the watch instead of a bare failure.
 */
class SystemSpeechTranscriber(
    private val context: Context,
    private val messages: Messages,
    /** Whether the host currently holds background-microphone rights (its microphone foreground service). */
    private val isVoiceServiceActive: () -> Boolean,
    /** Called when no default recognition service is configured, so the host can prompt the user. */
    private val onSetupNeeded: () -> Unit,
    private val decoder: AudioFrameDecoder = SpeexAudioFrameDecoder(),
) : TranscriptionProvider {

    /** Host-localized user-facing texts. */
    data class Messages(
        val androidVersionUnsupported: String,
        val noRecognizer: String,
        val noDefaultRecognizer: String,
        val voiceServiceNotActive: String,
    )

    override suspend fun canServeSession(): Boolean = true

    override suspend fun transcribe(
        encoderInfo: VoiceEncoderInfo,
        audioFrames: Flow<UByteArray>,
        isNotificationReply: Boolean,
    ): TranscriptionResult {
        Log.i(TAG, "transcribe: $encoderInfo (defaultRecognizer=${defaultRecognizer()})")
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return staticSuccess(messages.androidVersionUnsupported)
        }
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            return staticSuccess(messages.noRecognizer)
        }
        // isRecognitionAvailable() is true even when no service is the system default.
        if (defaultRecognizer().isNullOrBlank()) {
            onSetupNeeded()
            return staticSuccess(messages.noDefaultRecognizer)
        }
        // Don't pre-empt: let the platform decide whether background recognition is allowed. If it
        // refuses (ERROR_INSUFFICIENT_PERMISSIONS) the listener reports voiceServiceNotActive.
        Log.i(TAG, "voice service active: ${isVoiceServiceActive()}")

        val pcmDecoder = decoder.open(encoderInfo)
            ?: return TranscriptionResult.Error("Unsupported codec: ${encoderInfo::class.simpleName}")
        try {
            val (readPipe, writePipe) = ParcelFileDescriptor.createPipe()
            readPipe.use {
                ParcelFileDescriptor.AutoCloseOutputStream(writePipe).use { writeStream ->
                    val finished = CompletableDeferred<TranscriptionResult>()
                    val recognizer = startRecognizer(readPipe, encoderInfo.sampleRate.toInt(), finished)
                    return try {
                        // Answer before the firmware gives up on the session (as Core Devices does).
                        withTimeout(TRANSCRIPTION_BUDGET) {
                            pipeAudio(audioFrames, pcmDecoder::decode, writeStream, finished)
                            finished.await()
                        }.also { Log.i(TAG, "result: ${it.describe()}") }
                    } catch (_: TimeoutCancellationException) {
                        Log.w(TAG, "recognizer gave no result within $TRANSCRIPTION_BUDGET; cancelling")
                        // The firmware shows ConnectionError as "No connection"; a slow recognizer is
                        // a recognizer problem, so report it as one ("Error occurred. Try again.").
                        TranscriptionResult.Error("Recognizer timed out")
                    } finally {
                        withContext(Dispatchers.Main) { recognizer.destroy() }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "transcription failed", e)
            return TranscriptionResult.Error("Speech transcription failed: ${e.message}")
        } finally {
            pcmDecoder.close()
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private suspend fun startRecognizer(
        readPipe: ParcelFileDescriptor,
        sampleRate: Int,
        finished: CompletableDeferred<TranscriptionResult>,
    ): SpeechRecognizer = withContext(Dispatchers.Main) {
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, readPipe)
            .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
            .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
            .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, sampleRate)
        recognizer.setRecognitionListener(ResultListener(finished, messages))
        recognizer.startListening(intent)
        recognizer
    }

    /**
     * Decode and pipe watch audio to the recognizer. Termination paths (as in microPebble):
     *  1. audio source ends -> decoder closes channel + pipe -> EOF makes the recognizer finish;
     *  2. recognizer finishes early -> we close the pipe and cancel the decoder;
     *  3. slow recognizer -> unbounded channel keeps draining the source so StopTransfer still arrives.
     */
    private suspend fun pipeAudio(
        audioFrames: Flow<UByteArray>,
        decode: (UByteArray) -> ByteArray?,
        writeStream: ParcelFileDescriptor.AutoCloseOutputStream,
        finished: CompletableDeferred<TranscriptionResult>,
    ): Unit = coroutineScope {
        val decoded = Channel<ByteArray>(Channel.UNLIMITED)
        var frames = 0
        var bytes = 0
        val decoderJob = launch(Dispatchers.Default) {
            try {
                audioFrames.collect { frame ->
                    frames++
                    decode(frame)?.let { bytes += it.size; decoded.send(it) }
                }
            } finally {
                decoded.close()
                runCatching { writeStream.close() }
                Log.i(TAG, "audio ended: $frames frames -> $bytes PCM bytes, pipe closed (EOF to recognizer)")
            }
        }
        val finishWaiter = launch {
            finished.await()
            runCatching { writeStream.close() }
            decoderJob.cancel()
        }
        withContext(Dispatchers.IO) {
            try {
                for (pcm in decoded) {
                    if (finished.isCompleted) continue
                    writeStream.write(pcm)
                }
            } catch (_: IOException) {
                // Pipe closed by the recognizer finishing first; nothing more to deliver.
            } finally {
                decoderJob.cancel()
                finishWaiter.cancel()
            }
        }
    }

    private class ResultListener(
        private val finished: CompletableDeferred<TranscriptionResult>,
        private val messages: Messages,
    ) : RecognitionListener {
        private var partialText: String? = null
        private var partialConfidence: Float? = null

        override fun onResults(results: Bundle) {
            val text = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: partialText
            val confidence = results.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)?.firstOrNull()
                ?: partialConfidence ?: DEFAULT_CONFIDENCE
            finished.complete(
                if (text.isNullOrBlank()) TranscriptionResult.Failed
                else TranscriptionResult.Success(text.split(" ").map { TranscriptionWord(it, confidence) }),
            )
        }

        override fun onPartialResults(partialResults: Bundle) {
            partialText = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            partialConfidence = partialResults.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)?.firstOrNull()
        }

        override fun onError(error: Int) {
            Log.w(TAG, "recognizer onError($error)")
            finished.complete(
                when (error) {
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                    SpeechRecognizer.ERROR_SERVER,
                    SpeechRecognizer.ERROR_SERVER_DISCONNECTED,
                    -> TranscriptionResult.ConnectionError("Network error")
                    // Nothing recognisable was said: an empty result, not a failure.
                    SpeechRecognizer.ERROR_NO_MATCH -> TranscriptionResult.Success(emptyList())
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> staticSuccess(messages.voiceServiceNotActive)
                    else -> TranscriptionResult.Error("Recognizer error $error")
                },
            )
        }

        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun defaultRecognizer(): String? =
        Settings.Secure.getString(context.contentResolver, VOICE_RECOGNITION_SERVICE_SETTING)

    private companion object {
        const val TAG = "GravelVoice"
        // Settings.Secure.VOICE_RECOGNITION_SERVICE is @hide; the key itself is stable.
        const val VOICE_RECOGNITION_SERVICE_SETTING = "voice_recognition_service"

        fun TranscriptionResult.describe() = when (this) {
            is TranscriptionResult.Success -> "Success(${words.size} words)"
            is TranscriptionResult.Error -> "Error($message)"
            is TranscriptionResult.ConnectionError -> "ConnectionError($message)"
            else -> toString()
        }
        const val DEFAULT_CONFIDENCE = 0.5f
        val TRANSCRIPTION_BUDGET = PEBBLE_FW_TRANSCRIPTION_TIMEOUT - 1.seconds

        fun staticSuccess(text: String) =
            TranscriptionResult.Success(text.split(" ").map { TranscriptionWord(it, 1f) })
    }
}

package com.lazydevs.agate.core.voice

import co.touchlab.kermit.Logger
import io.rebble.libpebblecommon.voice.AudioFrameDecoder
import io.rebble.libpebblecommon.voice.PEBBLE_FW_TRANSCRIPTION_TIMEOUT
import io.rebble.libpebblecommon.voice.SpeexAudioFrameDecoder
import io.rebble.libpebblecommon.voice.TranscriptionProvider
import io.rebble.libpebblecommon.voice.TranscriptionResult
import io.rebble.libpebblecommon.voice.TranscriptionWord
import io.rebble.libpebblecommon.voice.VoiceEncoderInfo
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.get
import kotlinx.cinterop.set
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withTimeout
import platform.AVFAudio.AVAudioFormat
import platform.AVFAudio.AVAudioPCMBuffer
import platform.Foundation.NSError
import platform.Speech.SFSpeechAudioBufferRecognitionRequest
import platform.Speech.SFSpeechRecognitionResult
import platform.Speech.SFSpeechRecognitionTaskHintDictation
import platform.Speech.SFSpeechRecognizer
import platform.Speech.SFSpeechRecognizerAuthorizationStatus
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

/**
 * Watch dictation through Apple's speech recognizer: the watch's Speex frames are decoded to PCM
 * and streamed into an [SFSpeechAudioBufferRecognitionRequest] as they arrive. Recognition runs on
 * the device when the language supports it; otherwise Apple's recognizer decides.
 *
 * The iOS counterpart of SystemSpeechTranscriber. As there, problems the user can fix are sent
 * back *as the transcript* so the reason shows on the watch.
 */
@OptIn(ExperimentalForeignApi::class)
class AppleSpeechTranscriber(
    /** Host-localized texts, resolved per session. */
    private val messages: suspend () -> Messages,
    private val decoder: AudioFrameDecoder = SpeexAudioFrameDecoder(),
) : TranscriptionProvider {

    data class Messages(
        val notAuthorized: String,
        val unavailable: String,
    )

    override suspend fun canServeSession(): Boolean = true

    override suspend fun transcribe(
        encoderInfo: VoiceEncoderInfo,
        audioFrames: Flow<UByteArray>,
        isNotificationReply: Boolean,
    ): TranscriptionResult {
        log.i { "transcribe: $encoderInfo" }
        if (SFSpeechRecognizer.authorizationStatus() != SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusAuthorized) {
            return staticSuccess(messages().notAuthorized)
        }
        // The initializer returns nil when the phone's language has no recognizer.
        val recognizer = runCatching { SFSpeechRecognizer() }.getOrNull()
        if (recognizer == null || !recognizer.isAvailable()) return staticSuccess(messages().unavailable)

        val pcmDecoder = decoder.open(encoderInfo)
            ?: return TranscriptionResult.Error("Unsupported codec: ${encoderInfo::class.simpleName}")
        val format = AVAudioFormat(standardFormatWithSampleRate = encoderInfo.sampleRate.toDouble(), channels = 1u)
        val request = SFSpeechAudioBufferRecognitionRequest().apply {
            shouldReportPartialResults = false
            taskHint = SFSpeechRecognitionTaskHintDictation
            addsPunctuation = true
            requiresOnDeviceRecognition = recognizer.supportsOnDeviceRecognition
        }
        log.i { "on-device recognition: ${request.requiresOnDeviceRecognition}" }

        val finished = CompletableDeferred<TranscriptionResult>()
        val task = recognizer.recognitionTaskWithRequest(request) { result, error ->
            when {
                error != null -> finished.complete(error.toResult())
                result != null && result.isFinal() -> finished.complete(result.toResult())
            }
        }
        return try {
            // Answer before the firmware gives up on the session.
            withTimeout(TRANSCRIPTION_BUDGET) {
                var frames = 0
                audioFrames.collect { frame ->
                    // An empty frame would make a zero-capacity buffer, which iOS refuses (nil).
                    pcmDecoder.decode(frame)?.takeIf { it.size >= 2 }
                        ?.let { request.appendAudioPCMBuffer(it.toBuffer(format)) }
                    frames++
                }
                request.endAudio()
                log.i { "audio ended: $frames frames" }
                finished.await()
            }.also { log.i { "result: ${it.describe()}" } }
        } catch (_: TimeoutCancellationException) {
            log.w { "recognizer gave no result within $TRANSCRIPTION_BUDGET; cancelling" }
            TranscriptionResult.Error("Recognizer timed out")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.e(e) { "transcription failed" }
            TranscriptionResult.Error("Speech transcription failed: ${e.message}")
        } finally {
            task.cancel()
            pcmDecoder.close()
        }
    }

    private companion object {
        val log = Logger.withTag("AgateVoice")
        val TRANSCRIPTION_BUDGET = PEBBLE_FW_TRANSCRIPTION_TIMEOUT - 1.seconds
        const val DEFAULT_CONFIDENCE = 0.5f
        // kAFAssistantErrorDomain 1110: no speech detected.
        const val NO_SPEECH = 1110L

        /** 16-bit little-endian mono PCM to the Float32 buffer the recognizer takes. */
        fun ByteArray.toBuffer(format: AVAudioFormat): AVAudioPCMBuffer {
            val samples = size / 2
            val buffer = AVAudioPCMBuffer(pCMFormat = format, frameCapacity = samples.toUInt())
            buffer.frameLength = samples.toUInt()
            val channel = buffer.floatChannelData!![0]!!
            for (i in 0 until samples) {
                val sample = (this[2 * i].toInt() and 0xFF) or (this[2 * i + 1].toInt() shl 8)
                channel[i] = sample.toShort() / 32768f
            }
            return buffer
        }

        fun SFSpeechRecognitionResult.toResult(): TranscriptionResult {
            val text = bestTranscription.formattedString
            if (text.isBlank()) return TranscriptionResult.Success(emptyList())
            return TranscriptionResult.Success(text.split(" ").map { TranscriptionWord(it, DEFAULT_CONFIDENCE) })
        }

        fun NSError.toResult(): TranscriptionResult {
            log.w { "recognizer error: $domain $code $localizedDescription" }
            // Nothing recognisable was said: an empty result, not a failure.
            return if (code == NO_SPEECH) TranscriptionResult.Success(emptyList())
            else TranscriptionResult.Error("Recognizer error $code")
        }

        fun TranscriptionResult.describe() = when (this) {
            is TranscriptionResult.Success -> "Success(${words.size} words)"
            is TranscriptionResult.Error -> "Error($message)"
            is TranscriptionResult.ConnectionError -> "ConnectionError($message)"
            else -> toString()
        }

        fun staticSuccess(text: String) =
            TranscriptionResult.Success(text.split(" ").map { TranscriptionWord(it, 1f) })
    }
}

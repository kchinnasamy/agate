package com.lazydevs.agate.core.voice

import io.rebble.libpebblecommon.voice.AudioFrameDecoder
import io.rebble.libpebblecommon.voice.PEBBLE_FW_TRANSCRIPTION_TIMEOUT
import io.rebble.libpebblecommon.voice.SpeexAudioFrameDecoder
import io.rebble.libpebblecommon.voice.TranscriptionProvider
import io.rebble.libpebblecommon.voice.TranscriptionResult
import io.rebble.libpebblecommon.voice.TranscriptionWord
import io.rebble.libpebblecommon.voice.VoiceEncoderInfo
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** A downloaded model file and the language to ask of it ("en", or "auto" for a multilingual one). */
data class WhisperModelFile(val path: String, val language: String)

/**
 * Dictation on the phone with whisper.cpp: the watch's Speex audio is decoded to PCM and
 * transcribed by [engine]. The model stays loaded between dictations and is freed after [idle],
 * so it doesn't hold memory all day.
 */
class WhisperTranscriber(
    private val engine: WhisperEngine,
    private val model: () -> WhisperModelFile?,
    private val scope: CoroutineScope,
    private val threads: Int = 4,
    private val idle: Duration = 2.minutes,
    private val decoder: AudioFrameDecoder = SpeexAudioFrameDecoder(),
    private val worker: CoroutineDispatcher = Dispatchers.IO,
) : TranscriptionProvider {
    private val lock = Mutex()
    private var loaded: String? = null
    private var unloadJob: Job? = null

    override suspend fun canServeSession(): Boolean = model() != null

    override suspend fun transcribe(encoderInfo: VoiceEncoderInfo, audioFrames: Flow<UByteArray>, isNotificationReply: Boolean): TranscriptionResult {
        val file = model() ?: return TranscriptionResult.Error(NO_MODEL)
        val pcm = decoder.open(encoderInfo) ?: return TranscriptionResult.Error("Unsupported audio: ${encoderInfo::class.simpleName}")
        val samples = try {
            val chunks = mutableListOf<ByteArray>()
            audioFrames.collect { frame -> pcm.decode(frame)?.let(chunks::add) }
            pcm16(chunks)
        } finally {
            pcm.close()
        }
        if (samples.isEmpty()) return TranscriptionResult.Success(emptyList())
        return lock.withLock {
            unloadJob?.cancel()
            try {
                // Answer before the watch gives up on the session.
                withTimeout(BUDGET) {
                    withContext(worker) {
                        if (loaded != file.path) {
                            if (!engine.load(file.path)) return@withContext TranscriptionResult.Error(MODEL_UNREADABLE)
                            loaded = file.path
                        }
                        val text = engine.transcribe(samples, file.language, threads)
                            ?: return@withContext TranscriptionResult.Error("Whisper failed")
                        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                        TranscriptionResult.Success(words.map { TranscriptionWord(it, CONFIDENCE) })
                    }
                }
            } catch (e: TimeoutCancellationException) {
                engine.abort()
                TranscriptionResult.Error("Whisper took too long; try a faster model")
            } finally {
                scheduleUnload()
            }
        }
    }

    private fun scheduleUnload() {
        unloadJob = scope.launch {
            delay(idle)
            lock.withLock {
                withContext(worker) { engine.unload() }
                loaded = null
            }
        }
    }

    companion object {
        const val NO_MODEL = "No on-device model downloaded"
        const val MODEL_UNREADABLE = "The on-device model can't be read; download it again"
        private const val CONFIDENCE = 0.9f
        private val BUDGET = PEBBLE_FW_TRANSCRIPTION_TIMEOUT - 1.seconds

        /** Little-endian PCM-16 bytes, as the Speex decoder gives them, to samples. */
        fun pcm16(chunks: List<ByteArray>): ShortArray {
            val total = chunks.sumOf { it.size } / 2
            val out = ShortArray(total)
            var i = 0
            for (chunk in chunks) {
                var j = 0
                while (j + 1 < chunk.size && i < total) {
                    out[i++] = ((chunk[j].toInt() and 0xFF) or (chunk[j + 1].toInt() shl 8)).toShort()
                    j += 2
                }
            }
            return out
        }
    }
}

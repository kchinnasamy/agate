package com.lazydevs.gravel.core.voice

import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream

/**
 * Decodes watch audio frames and writes the PCM into [sink] for a recognizer that reads the
 * other end. Termination paths:
 *  1. the frames end -> the sink is closed (EOF makes the recognizer finish);
 *  2. [finished] completes early -> the sink is closed and decoding stops;
 *  3. a slow reader -> an unbounded channel keeps draining the frames so the source is never
 *     back-pressured (the watch would otherwise time out).
 * Pure JVM so it can be unit-tested without Android.
 */
internal class PcmPipe {

    data class Stats(val frames: Int, val pcmBytes: Int)

    suspend fun pump(
        frames: Flow<UByteArray>,
        decode: (UByteArray) -> ByteArray?,
        sink: OutputStream,
        finished: Deferred<*>,
    ): Stats = coroutineScope {
        val decoded = Channel<ByteArray>(Channel.UNLIMITED)
        var frameCount = 0
        var byteCount = 0
        val decoder = launch(Dispatchers.Default) {
            try {
                frames.collect { frame ->
                    frameCount++
                    decode(frame)?.let { byteCount += it.size; decoded.send(it) }
                }
            } finally {
                decoded.close()
                runCatching { sink.close() }
            }
        }
        val finishWaiter = launch {
            finished.join()
            runCatching { sink.close() }
            decoder.cancel()
        }
        withContext(Dispatchers.IO) {
            try {
                for (pcm in decoded) {
                    if (finished.isCompleted) continue
                    sink.write(pcm)
                }
            } catch (_: IOException) {
                // The reader closed first; nothing more to deliver.
            } finally {
                decoder.cancel()
                finishWaiter.cancel()
            }
        }
        Stats(frameCount, byteCount)
    }
}

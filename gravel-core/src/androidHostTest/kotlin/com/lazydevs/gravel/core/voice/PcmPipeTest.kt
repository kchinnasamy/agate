package com.lazydevs.gravel.core.voice

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PcmPipeTest {

    private class RecordingSink : ByteArrayOutputStream() {
        var closed = false
        override fun close() { closed = true; super.close() }
    }

    private fun frame(vararg b: Int) = UByteArray(b.size) { b[it].toUByte() }

    @Test
    fun `all decoded frames reach the sink and the sink is closed at the end`() = runTest {
        val sink = RecordingSink()
        val stats = PcmPipe().pump(
            frames = flowOf(frame(1), frame(2), frame(3)),
            decode = { f -> byteArrayOf(f[0].toByte(), f[0].toByte()) },
            sink = sink,
            finished = CompletableDeferred<Unit>(),
        )
        assertEquals(PcmPipe.Stats(frames = 3, pcmBytes = 6), stats)
        assertEquals(listOf<Byte>(1, 1, 2, 2, 3, 3), sink.toByteArray().toList())
        assertTrue(sink.closed, "EOF must be delivered when the audio ends")
    }

    @Test
    fun `frames the decoder rejects are skipped`() = runTest {
        val sink = RecordingSink()
        val stats = PcmPipe().pump(
            frames = flowOf(frame(1), frame(0), frame(2)),
            decode = { f -> if (f[0] == 0u.toUByte()) null else byteArrayOf(f[0].toByte()) },
            sink = sink,
            finished = CompletableDeferred<Unit>(),
        )
        assertEquals(PcmPipe.Stats(frames = 3, pcmBytes = 2), stats)
        assertEquals(listOf<Byte>(1, 2), sink.toByteArray().toList())
    }

    @Test
    fun `an early result stops decoding and closes the sink`() = runTest {
        val sink = RecordingSink()
        val finished = CompletableDeferred<String>()
        var produced = 0
        val endless = flow {
            while (true) {
                emit(frame(7))
                produced++
                if (produced == 5) finished.complete("done")
            }
        }
        PcmPipe().pump(endless, { byteArrayOf(7) }, sink, finished)
        assertTrue(sink.closed)
        assertTrue(produced < 1_000, "decoding must stop once the recognizer has answered (produced=$produced)")
    }
}

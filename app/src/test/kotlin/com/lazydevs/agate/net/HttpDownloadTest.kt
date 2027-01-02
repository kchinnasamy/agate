package com.lazydevs.agate.net

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.io.files.Path
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.net.InetSocketAddress
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class HttpDownloadTest {

    @get:Rule val folder = TemporaryFolder()

    @Test
    fun `a download streams, pieces arriving before the server has sent the rest`() {
        val firstPieceSeen = CountDownLatch(1)
        val piece = ByteArray(256 * 1024) { 7 }
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/model.bin") { exchange ->
                exchange.sendResponseHeaders(200, piece.size * 2L)
                exchange.responseBody.use { body ->
                    body.write(piece)
                    body.flush()
                    // A client that buffers the whole body never reports this piece, and gets half a file.
                    if (firstPieceSeen.await(10, TimeUnit.SECONDS)) body.write(piece)
                }
            }
            start()
        }
        try {
            val into = Path(folder.root.path, "model.bin")
            var received = 0L
            runBlocking {
                withTimeout(30.seconds) {
                    Http.download("http://127.0.0.1:${server.address.port}/model.bin", into) { _, n, _ ->
                        received += n
                        firstPieceSeen.countDown()
                    }
                }
            }
            assertEquals(piece.size * 2L, received)
            assertEquals(piece.size * 2L, File(into.toString()).length())
        } finally {
            server.stop(0)
        }
    }
}

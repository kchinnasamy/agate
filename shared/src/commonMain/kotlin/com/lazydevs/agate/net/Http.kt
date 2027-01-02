package com.lazydevs.agate.net

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.io.IOException
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/** Minimal HTTP for the few public, keyless services Agate talks to. Throws [IOException] on failure. */
object Http {
    private const val USER_AGENT = "Agate Pebble companion (+https://github.com/kchinnasamy/agate)"

    private val client by lazy { HttpClient { expectSuccess = false } }

    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): String {
        val (code, body) = getWithStatus(url, headers)
        if (code !in 200..299) throw IOException("HTTP $code for $url")
        return body
    }

    /** Status and body, 4xx/5xx included; only transport failures throw. */
    suspend fun getWithStatus(url: String, headers: Map<String, String> = emptyMap()): Pair<Int, String> = wrap {
        val r = client.get(url) { common(headers) }
        r.status.value to r.bodyAsText()
    }

    suspend fun post(url: String, body: String, headers: Map<String, String> = emptyMap()): String = wrap {
        val r = client.post(url) {
            common(headers)
            if (headers.keys.none { it.equals("Content-Type", true) }) contentType(ContentType.Application.Json)
            setBody(body)
        }
        if (!r.status.isSuccess()) throw IOException("HTTP ${r.status.value} for $url")
        r.bodyAsText()
    }

    /** A raw body in and the raw reply out, with its status and content type; only transport failures throw. */
    suspend fun postBytes(url: String, body: ByteArray, contentType: String): BytesReply = wrap {
        val r = client.post(url) {
            common(emptyMap())
            contentType(ContentType.parse(contentType))
            setBody(body)
        }
        BytesReply(r.status.value, r.headers["Content-Type"], r.bodyAsBytes())
    }

    class BytesReply(val status: Int, val contentType: String?, val body: ByteArray)

    /** Streams [url] into [into], telling [onChunk] each piece (for progress and hashing). */
    suspend fun download(url: String, into: Path, onChunk: (ByteArray, Int, Long?) -> Unit) = wrap {
        val r = client.get(url) { common(emptyMap()) }
        if (!r.status.isSuccess()) throw IOException("HTTP ${r.status.value} for $url")
        val length = r.headers["Content-Length"]?.toLongOrNull()
        into.parent?.let { SystemFileSystem.createDirectories(it) }
        val channel = r.bodyAsChannel()
        val buffer = ByteArray(64 * 1024)
        SystemFileSystem.sink(into).buffered().use { sink ->
            while (true) {
                val n = channel.readAvailable(buffer, 0, buffer.size)
                if (n < 0) break
                if (n > 0) {
                    sink.write(buffer, 0, n)
                    onChunk(buffer, n, length)
                } else if (channel.isClosedForRead) {
                    break
                }
            }
        }
    }

    suspend fun download(url: String, into: Path) = wrap {
        val r = client.get(url) { common(emptyMap()) }
        if (!r.status.isSuccess()) throw IOException("HTTP ${r.status.value} for $url")
        into.parent?.let { SystemFileSystem.createDirectories(it) }
        val channel = r.bodyAsChannel()
        val buffer = ByteArray(64 * 1024)
        SystemFileSystem.sink(into).buffered().use { sink ->
            while (true) {
                val n = channel.readAvailable(buffer, 0, buffer.size)
                if (n < 0) break
                if (n > 0) sink.write(buffer, 0, n) else if (channel.isClosedForRead) break
            }
        }
    }

    private fun io.ktor.client.request.HttpRequestBuilder.common(headers: Map<String, String>) {
        header("User-Agent", USER_AGENT)
        headers.forEach { (k, v) -> header(k, v) }
    }

    /** Every transport failure surfaces as [IOException], whatever the engine throws. */
    private inline fun <T> wrap(block: () -> T): T = try {
        block()
    } catch (e: IOException) {
        throw e
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        throw IOException(e.message ?: e::class.simpleName ?: "network error", e)
    }
}

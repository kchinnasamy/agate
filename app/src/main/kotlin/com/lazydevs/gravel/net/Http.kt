package com.lazydevs.gravel.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Minimal HTTP for the few public, keyless services Gravel talks to. Throws [IOException] on failure. */
object Http {
    private const val USER_AGENT = "Gravel Pebble companion (+https://github.com/kchinnasamy/gravel)"

    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): String =
        request(url, "GET", null, headers) { it.inputStream.bufferedReader().readText() }

    /** Status and body, 4xx/5xx included; only transport failures throw. */
    suspend fun getWithStatus(url: String, headers: Map<String, String> = emptyMap()): Pair<Int, String> =
        withContext(Dispatchers.IO) {
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 15_000
                conn.readTimeout = 30_000
                conn.setRequestProperty("User-Agent", USER_AGENT)
                headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                code to (stream?.bufferedReader()?.readText() ?: "")
            } finally {
                conn.disconnect()
            }
        }

    suspend fun post(url: String, body: String, headers: Map<String, String> = emptyMap()): String =
        request(url, "POST", body, headers) { it.inputStream.bufferedReader().readText() }

    suspend fun download(url: String, into: File) {
        request(url, "GET", null, emptyMap()) { conn ->
            into.parentFile?.mkdirs()
            conn.inputStream.use { input -> into.outputStream().use { input.copyTo(it) } }
        }
    }

    private suspend fun <T> request(url: String, method: String, body: String?, headers: Map<String, String>, read: (HttpURLConnection) -> T): T =
        withContext(Dispatchers.IO) {
            val conn = URL(url).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = method
                conn.connectTimeout = 15_000
                conn.readTimeout = 30_000
                conn.setRequestProperty("User-Agent", USER_AGENT)
                headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
                if (body != null) {
                    conn.doOutput = true
                    if ("Content-Type" !in headers) conn.setRequestProperty("Content-Type", "application/json")
                    conn.outputStream.use { it.write(body.toByteArray()) }
                }
                if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode} for $url")
                read(conn)
            } finally {
                conn.disconnect()
            }
        }
}

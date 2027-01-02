// Adapted from RebbleAsrService in Core Devices' mobileapp (pebble module), GPL-3.0-or-later.
// Agate keeps the request and reply format and moves the HTTP call behind Agate's Http helper.
package com.lazydevs.agate.voice.rebble

import co.touchlab.kermit.Logger
import com.lazydevs.agate.net.Http
import io.rebble.libpebblecommon.voice.TranscriptionResult
import io.rebble.libpebblecommon.voice.TranscriptionWord
import io.rebble.libpebblecommon.voice.VoiceEncoderInfo
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Rebble's dictation service (the Nuance protocol Pebble phones used): the watch's Speex frames
 * go up as one multipart request, and the words come back as a multipart reply. The account
 * token is part of the endpoint's host name, so no header carries it.
 */
object RebbleAsr {
    private val log = Logger.withTag("AgateRebble")
    private const val BOUNDARY = "--Nuance_NMSP_vutc5w1XobDdefsYG3wq"
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun transcribe(endpointHost: String, encoderInfo: VoiceEncoderInfo.Speex, fourCharLocale: String, frames: List<ByteArray>): TranscriptionResult {
        // Each watch frame starts with a 1-byte quality header the server doesn't strip.
        val audio = frames.mapNotNull { if (it.size <= 1) null else it.copyOfRange(1, it.size) }
        if (audio.isEmpty()) return TranscriptionResult.Error("No audio frames received")
        val body = requestBody(encoderInfo.sampleRate, encoderInfo.frameSize, encoderInfo.bitRate, fourCharLocale, audio)
        val reply = try {
            Http.postBytes("https://$endpointHost/NmspServlet/", body, "multipart/form-data; boundary=$BOUNDARY")
        } catch (e: Exception) {
            log.w(e) { "Rebble dictation request failed" }
            return TranscriptionResult.ConnectionError(e.message ?: "network error")
        }
        return when (reply.status) {
            200 -> parseReply(reply.contentType, reply.body)
            402 -> TranscriptionResult.Error(SUBSCRIPTION_REQUIRED)
            401 -> TranscriptionResult.Error(SIGN_IN_REJECTED)
            else -> TranscriptionResult.Error("Rebble dictation failed: ${reply.status}")
        }
    }

    const val SUBSCRIPTION_REQUIRED = "Rebble subscription required"
    const val SIGN_IN_REJECTED = "Rebble sign-in rejected; sign in again"

    fun requestBody(sampleRate: Long, frameSize: Int, bitRate: Int, fourCharLocale: String, frames: List<ByteArray>): ByteArray {
        val meta = """{"lang":"$fourCharLocale","codec":"speex","sample_rate":$sampleRate,"frame_size":$frameSize,"bit_rate":$bitRate}"""
        val parts = buildList {
            add("--$BOUNDARY\r\nContent-Disposition: form-data; name=\"MetaData\"\r\nContent-Type: application/JSON; charset=utf-8\r\n\r\n".encodeToByteArray())
            add(meta.encodeToByteArray())
            add(CRLF)
            frames.forEach { frame ->
                add("--$BOUNDARY\r\nContent-Disposition: form-data; name=\"audio\"\r\nContent-Type: audio/x-speex\r\n\r\n".encodeToByteArray())
                add(frame)
                add(CRLF)
            }
            add("--$BOUNDARY--\r\n".encodeToByteArray())
        }
        val out = ByteArray(parts.sumOf { it.size })
        var at = 0
        parts.forEach { it.copyInto(out, at); at += it.size }
        return out
    }

    /** The words from a QueryResult part; a QueryRetry (nothing heard) is an empty success. */
    fun parseReply(contentType: String?, body: ByteArray): TranscriptionResult {
        val boundary = contentType?.split(';')?.map { it.trim() }?.firstOrNull { it.startsWith("boundary=", ignoreCase = true) }
            ?.substringAfter('=')?.trim('"')
            ?: return TranscriptionResult.Error("Malformed Rebble dictation reply")
        for (part in splitMultipart(body, boundary)) {
            val split = indexOf(part, HEADER_END, 0)
            if (split < 0) continue
            val disposition = part.copyOfRange(0, split).decodeToString().lowercase()
            val content = part.copyOfRange(split + HEADER_END.size, part.size)
            if ("queryresult" in disposition) {
                return try {
                    val words = json.decodeFromString<QueryResult>(content.decodeToString().trim()).words.flatten()
                    // The first word carries a literal "\*no-space-before" marker from the Nuance protocol.
                    TranscriptionResult.Success(words.map { TranscriptionWord(it.word.removeSuffix("\\*no-space-before"), it.confidence.toFloatOrNull() ?: 0.9f) })
                } catch (e: Exception) {
                    log.w(e) { "Unreadable Rebble dictation result" }
                    TranscriptionResult.Error("Unreadable Rebble dictation reply")
                }
            }
            if ("queryretry" in disposition) return TranscriptionResult.Success(emptyList())
        }
        return TranscriptionResult.Error("Rebble dictation reply had no result")
    }

    private fun splitMultipart(body: ByteArray, boundary: String): List<ByteArray> {
        val delimiter = "--$boundary".encodeToByteArray()
        val parts = mutableListOf<ByteArray>()
        var from = 0
        while (true) {
            val start = indexOf(body, delimiter, from)
            if (start < 0) break
            var contentStart = start + delimiter.size
            if (contentStart + 1 < body.size && body[contentStart] == DASH && body[contentStart + 1] == DASH) break
            if (contentStart < body.size && body[contentStart] == CR) contentStart++
            if (contentStart < body.size && body[contentStart] == LF) contentStart++
            val next = indexOf(body, delimiter, contentStart)
            if (next < 0) break
            var contentEnd = next
            if (contentEnd > 0 && body[contentEnd - 1] == LF) contentEnd--
            if (contentEnd > 0 && body[contentEnd - 1] == CR) contentEnd--
            parts += body.copyOfRange(contentStart, contentEnd)
            from = next
        }
        return parts
    }

    private fun indexOf(haystack: ByteArray, needle: ByteArray, from: Int): Int {
        if (needle.isEmpty() || haystack.size - from < needle.size) return -1
        outer@ for (i in from..(haystack.size - needle.size)) {
            for (j in needle.indices) if (haystack[i + j] != needle[j]) continue@outer
            return i
        }
        return -1
    }

    private val CRLF = "\r\n".encodeToByteArray()
    private val HEADER_END = "\r\n\r\n".encodeToByteArray()
    private const val DASH = '-'.code.toByte()
    private const val CR = '\r'.code.toByte()
    private const val LF = '\n'.code.toByte()

    @Serializable
    private data class QueryResult(val words: List<List<Word>> = emptyList())

    @Serializable
    private data class Word(@SerialName("word") val word: String, @SerialName("confidence") val confidence: String)
}

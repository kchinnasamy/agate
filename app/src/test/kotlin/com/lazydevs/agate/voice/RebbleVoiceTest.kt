package com.lazydevs.agate.voice

import com.lazydevs.agate.voice.rebble.RebbleAsr
import com.lazydevs.agate.voice.rebble.RebbleVoice
import io.rebble.libpebblecommon.voice.TranscriptionResult
import io.rebble.libpebblecommon.voice.TranscriptionWord
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RebbleVoiceTest {

    private val stage2 = "https://boot.rebble.io/api/stage2/?access_token=abc123&t=1700000000"

    @Test
    fun `the sign-in link gives the https boot config url`() {
        val link = "pebble://custom-boot-config-url/https%3A%2F%2Fboot.rebble.io%2Fapi%2Fstage2%2F%3Faccess_token%3Dabc123%26t%3D1700000000"
        assertEquals(stage2, RebbleVoice.bootUrlFrom(link))
        assertEquals(stage2, RebbleVoice.bootUrlFrom("  $stage2 "), "the url inside the link, pasted on its own")
    }

    @Test
    fun `anything but an https url with a token is not a sign-in link`() {
        assertNull(RebbleVoice.bootUrlFrom("http://boot.rebble.io/api/stage2/?access_token=abc"))
        assertNull(RebbleVoice.bootUrlFrom("https://boot.rebble.io/api/stage2/"))
        assertNull(RebbleVoice.bootUrlFrom("pebble://appstore/123"))
        assertNull(RebbleVoice.bootUrlFrom("hello"))
    }

    @Test
    fun `the boot config request adds the platform path on Android and the locale everywhere`() {
        assertEquals(
            "https://boot.rebble.io/api/stage2/android/v3/999?access_token=abc123&t=1700000000&locale=en-AU&app_version=v9.9.9",
            RebbleVoice.bootConfigRequestUrl(stage2, "android", "en-AU"),
        )
        assertEquals(
            "https://boot.rebble.io/api/stage2/?access_token=abc123&t=1700000000&locale=en-AU&app_version=v9.9.9",
            RebbleVoice.bootConfigRequestUrl(stage2, "ios", "en-AU"),
        )
    }

    @Test
    fun `the phone's language and region pick the endpoint, then Auto, then the first`() {
        fun lang(locale: String) = RebbleVoice.Language("https://t-$locale.asr.rebble.io/NmspServlet/", locale)
        val languages = listOf(lang("en_US"), lang("en_GB"), lang("de_DE"), lang("Auto"))
        assertEquals("en_GB", RebbleVoice.pickLanguage(languages, "en", "en-GB")?.fourCharLocale)
        assertEquals("en_US", RebbleVoice.pickLanguage(languages, "en", "en-NZ")?.fourCharLocale)
        assertEquals("Auto", RebbleVoice.pickLanguage(languages, "ja", "ja-JP")?.fourCharLocale)
        assertEquals("de_DE", RebbleVoice.pickLanguage(listOf(lang("de_DE")), "ja", "ja-JP")?.fourCharLocale)
        assertNull(RebbleVoice.pickLanguage(emptyList(), "en", "en-US"))
    }

    @Test
    fun `the request is one metadata part and one audio part per frame`() {
        val body = RebbleAsr.requestBody(sampleRate = 16000, frameSize = 320, bitRate = 12800, fourCharLocale = "en_US", frames = listOf(byteArrayOf(1, 2), byteArrayOf(3)))
            .decodeToString()
        assertTrue(body.startsWith("----Nuance_NMSP_vutc5w1XobDdefsYG3wq\r\nContent-Disposition: form-data; name=\"MetaData\""))
        assertTrue("""{"lang":"en_US","codec":"speex","sample_rate":16000,"frame_size":320,"bit_rate":12800}""" in body)
        assertEquals(2, Regex("name=\"audio\"").findAll(body).count())
        assertTrue(body.endsWith("----Nuance_NMSP_vutc5w1XobDdefsYG3wq--\r\n"))
    }

    @Test
    fun `a QueryResult reply gives the words, without the no-space marker`() {
        val reply = "--b\r\nContent-Disposition: form-data; name=\"QueryResult\"\r\nContent-Type: application/JSON\r\n\r\n" +
            """{"words":[[{"word":"Hello\\*no-space-before","confidence":"0.8"},{"word":"there","confidence":"x"}]]}""" +
            "\r\n--b--\r\n"
        assertEquals(
            TranscriptionResult.Success(listOf(TranscriptionWord("Hello", 0.8f), TranscriptionWord("there", 0.9f))),
            RebbleAsr.parseReply("multipart/form-data; boundary=b", reply.encodeToByteArray()),
        )
    }

    @Test
    fun `a QueryRetry reply is an empty result, and a reply without a boundary is an error`() {
        val retry = "--b\r\nContent-Disposition: form-data; name=\"QueryRetry\"\r\n\r\n{}\r\n--b--\r\n"
        assertEquals(TranscriptionResult.Success(emptyList()), RebbleAsr.parseReply("multipart/form-data; boundary=\"b\"", retry.encodeToByteArray()))
        assertTrue(RebbleAsr.parseReply("application/json", retry.encodeToByteArray()) is TranscriptionResult.Error)
    }
}

package com.lazydevs.agate.voice

import com.lazydevs.agate.core.voice.WhisperEngine
import com.lazydevs.agate.core.voice.WhisperModelFile
import com.lazydevs.agate.core.voice.WhisperTranscriber
import com.lazydevs.agate.testing.MemoryKeyValueStore
import com.lazydevs.agate.testing.speexInfo
import com.lazydevs.agate.util.Sha256
import com.lazydevs.agate.voice.rebble.RebbleVoice
import com.lazydevs.agate.voice.whisper.WhisperModels
import io.rebble.libpebblecommon.voice.AudioFrameDecoder
import io.rebble.libpebblecommon.voice.AudioPcmDecoder
import io.rebble.libpebblecommon.voice.TranscriptionProvider
import io.rebble.libpebblecommon.voice.TranscriptionResult
import io.rebble.libpebblecommon.voice.TranscriptionWord
import io.rebble.libpebblecommon.voice.VoiceEncoderInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

class OnDeviceDictationTest {

    @Test
    fun `sha-256 matches the standard test vectors, fed whole or in pieces`() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", Sha256().hex())
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Sha256().apply { update("abc".encodeToByteArray()) }.hex())
        val long = "abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq".encodeToByteArray()
        val pieces = Sha256()
        long.toList().chunked(7).forEach { pieces.update(it.toByteArray()) }
        assertEquals("248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1", pieces.hex())
        val million = Sha256()
        val a = ByteArray(1000) { 'a'.code.toByte() }
        repeat(1000) { million.update(a) }
        assertEquals("cdc76e5c9914fb9281a1c7e284d73e67f1809a48a497200e046d39ccc7112cd0", million.hex())
    }

    @Test
    fun `decoded bytes become little-endian samples across chunks`() {
        // The second sample's bytes are split across two chunks; a lone trailing byte is dropped.
        assertEquals(listOf<Short>(1, 0x1234), WhisperTranscriber.pcm16(listOf(byteArrayOf(1, 0), byteArrayOf(0x34, 0x12))).toList())
        assertEquals(listOf<Short>(-1), WhisperTranscriber.pcm16(listOf(byteArrayOf(-1, -1, 7))).toList())
    }

    private class FakeEngine(var reply: String? = " Hello  there ") : WhisperEngine {
        val calls = mutableListOf<String>()
        override fun load(path: String): Boolean { calls += "load:$path"; return !path.endsWith("broken") }
        override fun transcribe(samples: ShortArray, language: String, threads: Int): String? { calls += "run:${samples.size}:$language"; return reply }
        override fun abort() { calls += "abort" }
        override fun unload() { calls += "unload" }
    }

    /** Stands in for Speex: each frame's bytes are the PCM. */
    private object PassThrough : AudioFrameDecoder {
        override fun open(encoderInfo: VoiceEncoderInfo) = object : AudioPcmDecoder {
            override fun decode(frame: UByteArray) = frame.toByteArray()
            override fun close() {}
        }
    }

    private val frames: Flow<UByteArray> = flowOf(ubyteArrayOf(1u, 0u, 2u, 0u), ubyteArrayOf(3u, 0u))
    private val speexLike = speexInfo()

    @Test
    fun `the model loads once, the words come back, and it is freed after idle`() = runTest {
        val engine = FakeEngine()
        val transcriber = WhisperTranscriber(engine, { WhisperModelFile("/m/base.en", "en") }, backgroundScope, decoder = PassThrough, idle = 2.minutes, worker = StandardTestDispatcher(testScheduler))
        assertEquals(TranscriptionResult.Success(listOf(TranscriptionWord("Hello", 0.9f), TranscriptionWord("there", 0.9f))), transcriber.transcribe(speexLike, frames, false))
        transcriber.transcribe(speexLike, frames, false)
        assertEquals(listOf("load:/m/base.en", "run:3:en", "run:3:en"), engine.calls)
        advanceTimeBy(3.minutes)
        runCurrent()
        assertEquals("unload", engine.calls.last())
    }

    @Test
    fun `no model or an unreadable one is reported, not thrown`() = runTest {
        val none = WhisperTranscriber(FakeEngine(), { null }, backgroundScope, decoder = PassThrough, worker = StandardTestDispatcher(testScheduler))
        assertEquals(TranscriptionResult.Error(WhisperTranscriber.NO_MODEL), none.transcribe(speexLike, frames, false))
        val broken = WhisperTranscriber(FakeEngine(), { WhisperModelFile("/m/broken", "en") }, backgroundScope, decoder = PassThrough, worker = StandardTestDispatcher(testScheduler))
        assertEquals(TranscriptionResult.Error(WhisperTranscriber.MODEL_UNREADABLE), broken.transcribe(speexLike, frames, false))
    }

    private class Named(val name: String) : TranscriptionProvider {
        override suspend fun transcribe(encoderInfo: VoiceEncoderInfo, audioFrames: Flow<UByteArray>, isNotificationReply: Boolean) =
            TranscriptionResult.Error(name)
        override suspend fun canServeSession() = true
    }

    @Test
    fun `dictation goes to the engine the user picked, and to the phone otherwise`() = runTest {
        var choice: String? = null
        val rebble = RebbleVoice(MemoryKeyValueStore(), "android")
        val router = DictationRouter({ choice }, Named("phone"), rebble, Named("whisper"))
        suspend fun target() = (router.transcribe(speexLike, frames, false) as TranscriptionResult.Error).message
        assertEquals("phone", target())
        choice = WhisperModels.choiceId("base.en")
        assertEquals("whisper", target())
        choice = SpeechRecognizers.REBBLE
        assertEquals(RebbleVoice.NOT_SIGNED_IN, target(), "a Rebble pick while signed out says so instead of using another service")
        choice = "com.example/.Recognizer"
        assertEquals("phone", target())
    }

    @Test
    fun `choice ids round-trip to model ids`() {
        assertEquals("tiny.en", WhisperModels.modelIdOf(WhisperModels.choiceId("tiny.en")))
        assertNull(WhisperModels.modelIdOf(SpeechRecognizers.REBBLE))
        assertNull(WhisperModels.modelIdOf(null))
    }

    @get:org.junit.Rule val folder = org.junit.rules.TemporaryFolder()

    @Test
    fun `an imported file is kept only when it is a whisper model`() = runTest {
        val models = WhisperModels(kotlinx.io.files.Path(folder.root.path, "models"), backgroundScope)
        val notAModel = folder.newFile("notes.txt").apply { writeText("hello") }
        assertEquals(false, models.import(kotlinx.io.files.Path(notAModel.path)))
        assertEquals(false, notAModel.exists(), "a rejected pick is cleaned up")
        val model = folder.newFile("mine.bin").apply { writeBytes("lmgg".encodeToByteArray() + ByteArray(100)) }
        assertEquals(true, models.import(kotlinx.io.files.Path(model.path)))
        assertEquals(com.lazydevs.agate.voice.whisper.ModelState.Ready, models.states.value[WhisperModels.IMPORTED])
        assertEquals(104L, models.importedBytes())
        assertEquals("auto", models.fileFor(WhisperModels.IMPORTED)?.language)
        models.delete(WhisperModels.IMPORTED)
        assertNull(models.fileFor(WhisperModels.IMPORTED))
    }

    @Test
    fun `the catalog has five distinct models, the small ones marked slow`() {
        assertEquals(5, WhisperModels.CATALOG.map { it.id }.toSet().size)
        assertEquals(listOf("small.en", "small"), WhisperModels.CATALOG.filter { it.slow }.map { it.id })
    }
}

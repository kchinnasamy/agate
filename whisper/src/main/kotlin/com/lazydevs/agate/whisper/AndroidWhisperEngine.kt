package com.lazydevs.agate.whisper

import com.lazydevs.agate.core.voice.WhisperEngine

/** whisper.cpp through JNI; the native side lives in native/agate_whisper. */
class AndroidWhisperEngine : WhisperEngine {
    private var handle = 0L

    override fun load(path: String): Boolean {
        unload()
        // The 2.6 MB library loads on first use, not at app start for everyone.
        native
        handle = nativeLoad(path)
        return handle != 0L
    }

    override fun transcribe(samples: ShortArray, language: String, threads: Int): String? =
        if (handle == 0L) null else nativeTranscribe(handle, samples, language, threads)

    override fun abort() {
        if (handle != 0L) nativeAbort()
    }

    override fun unload() {
        if (handle != 0L) nativeFree(handle)
        handle = 0L
    }

    private external fun nativeLoad(path: String): Long
    private external fun nativeTranscribe(handle: Long, samples: ShortArray, language: String, threads: Int): String?
    private external fun nativeAbort()
    private external fun nativeFree(handle: Long)

    private companion object {
        val native: Unit by lazy { System.loadLibrary("agate_whisper") }
    }
}

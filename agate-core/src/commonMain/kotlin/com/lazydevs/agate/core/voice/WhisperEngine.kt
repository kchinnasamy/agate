package com.lazydevs.agate.core.voice

/**
 * whisper.cpp behind one small interface: Android reaches it through JNI, iOS through
 * Kotlin/Native. One model is open at a time; calls are not made concurrently.
 */
interface WhisperEngine {
    /** Opens [path], replacing any open model; false when the file can't be read. */
    fun load(path: String): Boolean

    /** 16 kHz mono PCM-16 in, text out; null on failure. [language] is ISO 639-1 or "auto". */
    fun transcribe(samples: ShortArray, language: String, threads: Int): String?

    /** Stops a running [transcribe] early; it then returns "". */
    fun abort()

    fun unload()
}

package com.lazydevs.agate.core.voice

import agateWhisper.agate_whisper_free
import agateWhisper.agate_whisper_free_text
import agateWhisper.agate_whisper_load
import agateWhisper.agate_whisper_transcribe
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.nativeHeap
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value

/** whisper.cpp through Kotlin/Native; the native side lives in native/agate_whisper. */
@OptIn(ExperimentalForeignApi::class)
class IosWhisperEngine : WhisperEngine {
    private var model: COpaquePointer? = null
    private val abortFlag = nativeHeap.alloc<IntVar>()

    override fun load(path: String): Boolean {
        unload()
        model = agate_whisper_load(path)
        return model != null
    }

    override fun transcribe(samples: ShortArray, language: String, threads: Int): String? {
        val open = model ?: return null
        val text = samples.usePinned { pinned ->
            agate_whisper_transcribe(open, pinned.addressOf(0), samples.size, language, threads, abortFlag.ptr)
        } ?: return null
        return try {
            text.toKString()
        } finally {
            agate_whisper_free_text(text)
        }
    }

    override fun abort() {
        abortFlag.value = 1
    }

    override fun unload() {
        model?.let { agate_whisper_free(it) }
        model = null
    }
}

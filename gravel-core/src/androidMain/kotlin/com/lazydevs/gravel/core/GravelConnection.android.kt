package com.lazydevs.gravel.core

import android.content.Context
import io.rebble.libpebblecommon.connection.AppContext
import io.rebble.libpebblecommon.js.HttpInterceptor
import io.rebble.libpebblecommon.voice.TranscriptionProvider

/**
 * Android entry point: libpebble3's AppContext must wrap the Application. Pass a
 * [TranscriptionProvider] (e.g. SystemSpeechTranscriber) to enable watch dictation; without one,
 * dictation sessions are accepted but discarded.
 */
fun GravelConnection(
    context: Context,
    transcription: TranscriptionProvider? = null,
    firmwareUpdates: FirmwareUpdateSource? = null,
    httpInterceptors: List<HttpInterceptor> = emptyList(),
): GravelConnection {
    val appContext = AppContext(context.applicationContext)
    return if (transcription == null) GravelConnection(appContext, firmwareUpdates = firmwareUpdates, httpInterceptors = httpInterceptors)
    else GravelConnection(appContext, transcription, firmwareUpdates, httpInterceptors)
}

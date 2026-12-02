@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)

package com.lazydevs.gravel

import android.app.Application
import android.util.Log
import io.rebble.libpebblecommon.LibPebbleConfig
import io.rebble.libpebblecommon.connection.AppContext
import io.rebble.libpebblecommon.connection.FirmwareUpdateCheckResult
import io.rebble.libpebblecommon.connection.LibPebble
import io.rebble.libpebblecommon.connection.LibPebble3
import io.rebble.libpebblecommon.connection.TokenProvider
import io.rebble.libpebblecommon.connection.WebServices
import io.rebble.libpebblecommon.services.WatchInfo
import io.rebble.libpebblecommon.voice.TranscriptionProvider
import io.rebble.libpebblecommon.voice.TranscriptionResult
import io.rebble.libpebblecommon.voice.TranscriptionWord
import io.rebble.libpebblecommon.voice.VoiceEncoderInfo
import io.rebble.libpebblecommon.web.LockerModelWrapper
import kotlinx.coroutines.flow.Flow
import kotlin.uuid.Uuid

const val TAG = "Gravel"

/** Gravel is an account-free bridge, so it has no cloud backend. These stubs satisfy
 *  libpebble3's injected service interfaces without reaching any server. */
private class NoBackendWebServices : WebServices {
    override suspend fun fetchLocker(): LockerModelWrapper? = null
    override suspend fun removeFromLocker(id: Uuid): Boolean = false
    override suspend fun checkForFirmwareUpdate(watch: WatchInfo, force: Boolean): FirmwareUpdateCheckResult =
        FirmwareUpdateCheckResult.FoundNoUpdate
    override fun uploadMemfaultChunk(chunk: ByteArray, watchInfo: WatchInfo) {}
    override fun uploadAnalyticsHeartbeat(payload: ByteArray, watchInfo: WatchInfo) {}
}

private class NoBackendTokenProvider : TokenProvider {
    override suspend fun getDevToken(): String? = null
}

/**
 * Receives the watch's dictation audio (Speex frames) over the connection Gravel owns.
 *
 * TODO(dictation): forward real transcripts to the client app. Options proven viable by the
 *  spike: run an on-device recogniser here and return the words, or hand the audio to the
 *  client. For now this logs the session and returns a placeholder so the watch gets a result.
 */
private class GravelTranscriber : TranscriptionProvider {
    override suspend fun canServeSession(): Boolean = true
    override suspend fun transcribe(
        encoderInfo: VoiceEncoderInfo,
        audioFrames: Flow<UByteArray>,
        isNotificationReply: Boolean,
    ): TranscriptionResult {
        var frames = 0
        var bytes = 0
        audioFrames.collect { frames++; bytes += it.size }
        Log.i(TAG, "voice session: $frames speex frames / $bytes bytes (encoder=$encoderInfo)")
        return TranscriptionResult.Success(listOf(TranscriptionWord("", 1.0f)))
    }
}

class GravelApp : Application() {
    lateinit var lib: LibPebble
        private set

    override fun onCreate() {
        super.onCreate()
        lib = LibPebble3.create(
            defaultConfig = LibPebbleConfig(),
            webServices = NoBackendWebServices(),
            appContext = AppContext(this),
            tokenProvider = NoBackendTokenProvider(),
            proxyTokenProvider = kotlinx.coroutines.flow.MutableStateFlow(null),
            transcriptionProvider = GravelTranscriber(),
        )
        lib.init()
        Log.i(TAG, "LibPebble created + init()")
    }
}

val android.content.Context.gravelLib: LibPebble get() = (applicationContext as GravelApp).lib

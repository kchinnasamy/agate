@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)

package com.lazydevs.gravel.core

import io.rebble.libpebblecommon.LibPebbleConfig
import io.rebble.libpebblecommon.connection.ActiveDevice
import io.rebble.libpebblecommon.connection.AppContext
import io.rebble.libpebblecommon.connection.ConnectedPebbleDevice
import io.rebble.libpebblecommon.connection.ConnectingPebbleDevice
import io.rebble.libpebblecommon.connection.KnownPebbleDevice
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.uuid.Uuid

internal fun log(msg: String) = println("Gravel: $msg")

/** Gravel is account-free and has no cloud backend; these stubs satisfy libpebble3's
 *  injected service interfaces without reaching any server. All in commonMain — the
 *  libpebble3 interfaces are themselves common. */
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

/** Receives the watch's dictation audio (Speex frames). App-agnostic: logs the session and
 *  returns a placeholder. A consumer that wants real transcription supplies its own provider. */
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
        log("voice session: $frames speex frames / $bytes bytes (encoder=$encoderInfo)")
        return TranscriptionResult.Success(listOf(TranscriptionWord("", 1.0f)))
    }
}

/**
 * The app-agnostic heart of Gravel: owns a libpebble3 connection and exposes a tiny platform-neutral
 * surface (scan, observe watches, auto-connect). Shared by the Android bridge app and any future iOS
 * consumer. It knows nothing about Wristotle or any specific client app.
 */
class GravelConnection(
    appContext: AppContext,
    transcription: TranscriptionProvider = GravelTranscriber(),
) {
    val lib: LibPebble = LibPebble3.create(
        defaultConfig = LibPebbleConfig(),
        webServices = NoBackendWebServices(),
        appContext = appContext,
        tokenProvider = NoBackendTokenProvider(),
        proxyTokenProvider = MutableStateFlow(null),
        transcriptionProvider = transcription,
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Emits the current set of known/discovered watches and their connection state. */
    val watches get() = lib.watches

    fun init() {
        lib.init()
        log("LibPebble created + init()")
    }

    /**
     * True once libpebble3 reports a previously paired watch, false if none shows up within
     * [timeout]. The known-watch list is loaded from the database asynchronously after init(),
     * so callers that run right after process start (e.g. a boot receiver) must wait briefly.
     */
    suspend fun hasKnownWatch(timeout: Duration): Boolean =
        withTimeoutOrNull(timeout) {
            lib.watches.first { devices -> devices.any { it is KnownPebbleDevice } }
        } != null

    /** Drop the active connection(s). The watch starts advertising again once disconnected. */
    suspend fun disconnectAll() {
        lib.watches.first().filterIsInstance<ActiveDevice>().forEach { it.disconnect() }
    }

    /** Connect every known watch that is not already connecting/connected. */
    suspend fun connectKnown() {
        lib.watches.first().forEach { d ->
            if (d is KnownPebbleDevice && d !is ConnectingPebbleDevice && d !is ConnectedPebbleDevice) d.connect()
        }
    }

    fun startScan() {
        log("startBleScan()")
        lib.startBleScan()
    }

    /** Connect every bonded/discovered watch that isn't already active, as they appear. */
    fun autoConnect() {
        val attempted = mutableSetOf<Any>()
        scope.launch {
            lib.watches.collect { devices ->
                for (d in devices) {
                    val active = d is ConnectingPebbleDevice || d is ConnectedPebbleDevice
                    if (!active && attempted.add(d.identifier)) {
                        log("connect() '${d.name}'")
                        d.connect()
                    }
                }
            }
        }
    }
}

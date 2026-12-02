@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)

package com.lazydevs.gravel.core

import io.rebble.libpebblecommon.LibPebbleConfig
import io.rebble.libpebblecommon.connection.ActiveDevice
import io.rebble.libpebblecommon.connection.AppContext
import io.rebble.libpebblecommon.connection.PebbleDevice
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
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

    /** Emits the current set of known/discovered watches and their connection state. */
    val watches get() = lib.watches

    /** True while libpebble3 scans for nearby watches over BLE. */
    val isScanning get() = lib.isScanningBle

    /** Whether the phone's Bluetooth is on (scanning and connecting need it). */
    val bluetoothEnabled get() = lib.bluetoothEnabled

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

    private var droppedForDialog: Set<String> = emptySet()

    /**
     * Drop the active connection(s) temporarily (e.g. while a system dialog needs the watch to be
     * discoverable); [reconnectDropped] brings exactly those back. libpebble3 itself reconnects
     * known watches the user has not disconnected on purpose (its connectGoal), so there is no
     * auto-connect loop here, and a nearby watch is never paired without the user choosing it.
     */
    suspend fun disconnectAll() {
        val active = lib.watches.first().filterIsInstance<ActiveDevice>()
        droppedForDialog = active.map { (it as PebbleDevice).identifier.asString }.toSet()
        active.forEach { it.disconnect() }
    }

    suspend fun reconnectDropped() {
        val ids = droppedForDialog
        droppedForDialog = emptySet()
        if (ids.isEmpty()) return
        lib.watches.first().forEach { d ->
            if (d is KnownPebbleDevice && d.identifier.asString in ids && d !is ActiveDevice) d.connect()
        }
    }

    fun startScan() {
        log("startBleScan()")
        lib.startBleScan()
    }

    fun stopScan() = lib.stopBleScan()
}

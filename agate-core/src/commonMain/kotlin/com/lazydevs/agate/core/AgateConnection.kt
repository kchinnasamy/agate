@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)

package com.lazydevs.agate.core

import co.touchlab.kermit.Logger
import io.rebble.libpebblecommon.LibPebbleConfig
import io.rebble.libpebblecommon.connection.ActiveDevice
import io.rebble.libpebblecommon.connection.ConnectedPebbleDevice
import io.rebble.libpebblecommon.connection.ConnectionFailureReason
import io.rebble.libpebblecommon.connection.ConnectingPebbleDevice
import io.rebble.libpebblecommon.connection.AppContext
import io.rebble.libpebblecommon.connection.PebbleDevice
import io.rebble.libpebblecommon.connection.KnownPebbleDevice
import io.rebble.libpebblecommon.connection.FirmwareUpdateCheckResult
import io.rebble.libpebblecommon.connection.LibPebble
import io.rebble.libpebblecommon.connection.LibPebble3
import io.rebble.libpebblecommon.connection.TokenProvider
import io.rebble.libpebblecommon.connection.UserFacingError
import io.rebble.libpebblecommon.connection.WebServices
import io.rebble.libpebblecommon.connection.bt.BluetoothState
import io.rebble.libpebblecommon.js.HttpInterceptor
import io.rebble.libpebblecommon.js.InjectedPKJSHttpInterceptors
import io.rebble.libpebblecommon.services.WatchInfo
import io.rebble.libpebblecommon.voice.TranscriptionProvider
import io.rebble.libpebblecommon.voice.TranscriptionResult
import io.rebble.libpebblecommon.voice.TranscriptionWord
import io.rebble.libpebblecommon.voice.VoiceEncoderInfo
import io.rebble.libpebblecommon.web.LockerModelWrapper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.uuid.Uuid

internal fun log(msg: String) = println("Agate: $msg")

/**
 * Where firmware updates come from. Agate has no backend of its own; a consumer may plug in a
 * public source (Agate's Android app reads the PebbleOS GitHub releases). Without one, the
 * watch is simply never offered an update.
 */
fun interface FirmwareUpdateSource {
    suspend fun check(watch: WatchInfo, force: Boolean): FirmwareUpdateCheckResult
}

/**
 * The watch's hourly analytics records, raw, as they arrive. One process holds one connection,
 * so this lives outside it; a reader that starts late misses what came before.
 */
private val heartbeatRecords = MutableSharedFlow<ByteArray>(extraBufferCapacity = 64)

/** Agate is account-free and has no cloud backend; these stubs satisfy libpebble3's
 *  injected service interfaces without reaching any server. All in commonMain — the
 *  libpebble3 interfaces are themselves common. */
private class NoBackendWebServices(private val firmware: FirmwareUpdateSource?) : WebServices {
    override suspend fun fetchLocker(): LockerModelWrapper? = null
    override suspend fun removeFromLocker(id: Uuid): Boolean = false
    override suspend fun checkForFirmwareUpdate(watch: WatchInfo, force: Boolean): FirmwareUpdateCheckResult =
        firmware?.check(watch, force) ?: FirmwareUpdateCheckResult.FoundNoUpdate
    // Watch telemetry stays on the phone: the hourly heartbeat feeds the Battery screen.
    override fun uploadMemfaultChunk(chunk: ByteArray, watchInfo: WatchInfo) {
        analyticsLog.d { "Memfault chunk, ${chunk.size} bytes (not uploaded)" }
    }

    // Called from libpebble3's datalogging handling; nothing here may throw into it.
    override fun uploadAnalyticsHeartbeat(payload: ByteArray, watchInfo: WatchInfo) {
        try {
            analyticsLog.d {
                "Heartbeat v${payload.firstOrNull()?.toUByte() ?: "?"}, ${payload.size} bytes, " +
                    "fw ${watchInfo.runningFwVersion.stringVersion}"
            }
            if (!heartbeatRecords.tryEmit(payload)) analyticsLog.w { "Heartbeat dropped: nothing is reading them fast enough" }
        } catch (e: Exception) {
            analyticsLog.e(e) { "Heartbeat not handled" }
        }
    }

    private val analyticsLog = Logger.withTag("AgateAnalytics")
}

private class NoBackendTokenProvider : TokenProvider {
    override suspend fun getDevToken(): String? = null
}

/** Receives the watch's dictation audio (Speex frames). App-agnostic: logs the session and
 *  returns a placeholder. A consumer that wants real transcription supplies its own provider. */
private class AgateTranscriber : TranscriptionProvider {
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
 * The app-agnostic heart of Agate: owns a libpebble3 connection and exposes a tiny platform-neutral
 * surface (scan, observe watches, auto-connect). Shared by the Android bridge app and any future iOS
 * consumer. It knows nothing about Wristotle or any specific client app.
 */
class AgateConnection(val lib: LibPebble) : WatchRepository {

    constructor(
        appContext: AppContext,
        transcription: TranscriptionProvider = AgateTranscriber(),
        firmwareUpdates: FirmwareUpdateSource? = null,
        /** Answer selected PebbleKit JS HTTP calls on the phone (e.g. dead weather APIs). */
        httpInterceptors: List<HttpInterceptor> = emptyList(),
        /** Used on first launch only; libpebble3 persists its config after that. */
        defaultConfig: LibPebbleConfig = LibPebbleConfig(),
    ) : this(
        LibPebble3.create(
            defaultConfig = defaultConfig,
            webServices = NoBackendWebServices(firmwareUpdates),
            appContext = appContext,
            tokenProvider = NoBackendTokenProvider(),
            proxyTokenProvider = MutableStateFlow(null),
            transcriptionProvider = transcription,
            injectedPKJSHttpInterceptors = InjectedPKJSHttpInterceptors(httpInterceptors),
        ),
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The watch's hourly analytics records, raw; decode them with `Heartbeat.decode`. */
    val heartbeats: SharedFlow<ByteArray> get() = heartbeatRecords

    /** libpebble3's own device objects; the UI uses [watches] instead. */
    val devices get() = lib.watches

    override val watches: Flow<List<WatchSummary>> = lib.watches.map { list -> list.map { it.toInfo() } }

    override val isScanning: StateFlow<Boolean> get() = lib.isScanningBle

    override val bluetoothOn: StateFlow<Boolean> =
        lib.bluetoothEnabled.map { it == BluetoothState.Enabled }
            .stateIn(scope, SharingStarted.Eagerly, lib.bluetoothEnabled.value == BluetoothState.Enabled)

    override fun connect(id: String) = withDevice(id) { it.connect() }
    override fun rename(id: String, nickname: String?) = withDevice(id) { (it as? KnownPebbleDevice)?.setNickname(nickname?.trim()?.takeIf { n -> n.isNotEmpty() }) }

    override suspend fun screenshot(id: String): Screenshot? {
        val device = lib.watches.first().firstOrNull { it.identifier.asString == id } as? ConnectedPebbleDevice ?: return null
        val bitmap = device.takeScreenshot() ?: return null
        return Screenshot(bitmap.width, bitmap.height, bitmap.pixels)
    }

    override val otherCompanionApps: Flow<List<String>> = lib.otherPebbleCompanionAppsInstalled().map { apps -> apps.map { it.name } }

    override val errors: Flow<UserError> = lib.userFacingErrors.map {
        UserError(it.message, (it as? UserFacingError.MissingCompanionApp)?.downloadUrl)
    }
    override fun disconnect(id: String) = withDevice(id) { (it as? ActiveDevice)?.disconnect() }
    override fun forget(id: String) = withDevice(id) { (it as? KnownPebbleDevice)?.forget() }

    private fun withDevice(id: String, block: (PebbleDevice) -> Unit) {
        scope.launch { lib.watches.first().firstOrNull { it.identifier.asString == id }?.let(block) }
    }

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

    private val autoConnected = mutableSetOf<String>()

    /**
     * Connect paired watches that have never connected. After a reinstall libpebble3 seeds the
     * watches the phone is already bonded to, but leaves them for the user to connect; a bonded
     * watch is ours, so connect it. Once per watch per process, so a failing watch does not loop.
     */
    fun connectNeverConnectedWatches(scope: CoroutineScope) {
        scope.launch {
            lib.watches.collect { devices ->
                devices.filterIsInstance<KnownPebbleDevice>()
                    .filter { it !is ActiveDevice && it.lastConnected == Instant.DISTANT_PAST }
                    .filter { autoConnected.add(it.identifier.asString) }
                    .forEach {
                        log("connecting never-connected watch ${it.name}")
                        it.connect()
                    }
            }
        }
    }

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

    override fun startScan() {
        log("startBleScan()")
        lib.startBleScan()
    }

    override fun stopScan() = lib.stopBleScan()
}

internal fun PebbleDevice.toInfo(): WatchSummary = WatchSummary(
    id = identifier.asString,
    name = displayName(),
    paired = this is KnownPebbleDevice,
    link = when (this) {
        is ConnectedPebbleDevice -> WatchLink.Connected
        is ConnectingPebbleDevice -> WatchLink.Connecting
        else -> WatchLink.Disconnected
    },
    firmware = (this as? KnownPebbleDevice)?.runningFwVersion,
    failure = connectionFailureInfo?.let { "${it.reason} (${it.times}x)" },
    battery = (this as? ConnectedPebbleDevice)?.batteryLevel,
    pairingLost = connectionFailureInfo?.reason in PAIRING_FAILURES,
    failures = if (this is ActiveDevice) 0 else connectionFailureInfo?.times ?: 0,
    nickname = nickname,
)

/** Failures that mean the bond is gone on one side; retrying cannot fix them. */
private val PAIRING_FAILURES = setOf(
    ConnectionFailureReason.GattInsufficientAuth,
    ConnectionFailureReason.CreateBondFailed,
    ConnectionFailureReason.PairingTimedOut,
    ConnectionFailureReason.ReadPairingTrigger,
)

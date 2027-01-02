package com.lazydevs.agate.ios

import com.lazydevs.agate.battery.BatteryHistory
import com.lazydevs.agate.apps.LibPebbleLockerRepository
import com.lazydevs.agate.apps.LockerAppKind
import com.lazydevs.agate.apps.LockerRepository
import com.lazydevs.agate.calendar.LibPebbleCalendarRepository
import com.lazydevs.agate.contacts.LibPebbleContactsRepository
import com.lazydevs.agate.core.AgateConnection
import com.lazydevs.agate.core.createAgateConnection
import com.lazydevs.agate.core.forAgateIos
import com.lazydevs.agate.core.voice.AppleSpeechTranscriber
import com.lazydevs.agate.res.Res
import com.lazydevs.agate.res.voice_error_ios_not_authorized
import com.lazydevs.agate.res.voice_error_ios_unavailable
import org.jetbrains.compose.resources.getString
import com.lazydevs.agate.logging.FileLogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import com.lazydevs.agate.firmware.LibPebbleFirmwareRepository
import com.lazydevs.agate.health.LibPebbleHealthRepository
import com.lazydevs.agate.language.LibPebbleLanguageRepository
import com.lazydevs.agate.notifications.LibPebbleNotificationSettings
import com.lazydevs.agate.settings.LibPebblePhoneSettings
import com.lazydevs.agate.settings.LibPebbleWatchSettingsRepository
import com.lazydevs.agate.settings.ShortcutOption
import com.lazydevs.agate.store.DefaultStoreRepository
import com.lazydevs.agate.ui.AgateGraph
import com.lazydevs.agate.notifications.NotificationsStatus
import com.lazydevs.agate.calendar.CalendarAccess
import com.lazydevs.agate.voice.VoiceStatus
import com.lazydevs.agate.companion.CompanionLink
import com.lazydevs.agate.calls.CallAccess
import com.lazydevs.agate.weather.WeatherAccess
import com.lazydevs.agate.connection.BluetoothAccess
import com.lazydevs.agate.settings.AlertPrefs
import com.lazydevs.agate.developer.DeveloperRepository
import com.lazydevs.agate.weather.WeatherRepository
import kotlinx.coroutines.flow.map
import kotlinx.io.files.Path
import com.lazydevs.agate.util.DefaultsKeyValueStore
import com.lazydevs.agate.weather.DefaultWeatherRepository
import com.lazydevs.agate.weather.FAHRENHEIT_REGIONS
import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleCountryCode
import platform.Foundation.currentLocale
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.NSUserDefaults
import com.lazydevs.agate.plugins.registerAgatePlugins
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ReportUnhandledExceptionHook
import kotlin.native.setUnhandledExceptionHook
import kotlin.native.terminateWithUnhandledException

/** The iOS dependency graph: libpebble3-backed repositories plus the iOS stand-ins. */
class IosGraph : AgateGraph {
    private val cacheDir: Path = Path(
        (NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true).firstOrNull() as? String) ?: "/tmp",
    )
    private val fileLogWriter = FileLogWriter(Path(cacheDir, "logs"))
    internal val logs = IosLogs(fileLogWriter, Path(cacheDir, "logs", "export"))

    init {
        // Capture libpebble3's logs to a rolling file before it logs anything (for 'Share logs').
        Logger.addLogWriter(fileLogWriter)
        logUncaughtExceptions(fileLogWriter)
    }

    internal val speech = IosSpeechAccess()

    /** Dictation through Apple's speech recognizer; texts are localized here, not in core. */
    private val transcriber = AppleSpeechTranscriber(
        messages = {
            AppleSpeechTranscriber.Messages(
                notAuthorized = getString(Res.string.voice_error_ios_not_authorized),
                unavailable = getString(Res.string.voice_error_ios_unavailable),
            )
        },
    )

    private val whisperScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default)
    override val whisperModels: com.lazydevs.agate.voice.whisper.WhisperModels = com.lazydevs.agate.voice.whisper.WhisperModels(
        Path(
            (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).firstOrNull() as? String) ?: cacheDir.toString(),
            "whisper-models",
        ),
        whisperScope,
    )
    private val whisperTranscriber = com.lazydevs.agate.core.voice.WhisperTranscriber(
        engine = com.lazydevs.agate.core.voice.IosWhisperEngine(),
        model = { com.lazydevs.agate.voice.whisper.WhisperModels.modelIdOf(speechRecognizers.chosen.value)?.let(whisperModels::fileFor) },
        scope = whisperScope,
        threads = platform.Foundation.NSProcessInfo.processInfo.activeProcessorCount.toInt().coerceIn(1, 4),
    )

    override val rebbleVoice = com.lazydevs.agate.voice.rebble.RebbleVoice(
        DefaultsKeyValueStore("rebble", NSUserDefaults.standardUserDefaults),
        platform = "ios",
    )
    override val connection: AgateConnection = createAgateConnection(
        com.lazydevs.agate.voice.DictationRouter({ speechRecognizers.chosen.value }, transcriber, rebbleVoice, whisperTranscriber),
    )
    private val lib get() = connection.lib
    private val defaults = NSUserDefaults.standardUserDefaults

    override val notificationsStatus: NotificationsStatus = IosNotificationsStatus
    internal val location = IosLocation()
    override val calendarAccess: CalendarAccess = IosCalendarAccess(lib)
    override val voiceStatus: VoiceStatus = speech
    /** Apple's recognizer, or Rebble once picked; Agate's own Whisper comes later. */
    override val speechRecognizers: com.lazydevs.agate.voice.SpeechRecognizers by lazy {
        val store = DefaultsKeyValueStore("voice", defaults)
        object : com.lazydevs.agate.voice.SpeechRecognizers {
            override val defaultName: String = "Apple Speech"
            override fun installed(): List<com.lazydevs.agate.voice.RecognizerOption> = emptyList()
            override val chosen = kotlinx.coroutines.flow.MutableStateFlow(store.getString("recognizer", null))
            override fun choose(id: String?) {
                store.putString("recognizer", id)
                chosen.value = id
            }
        }
    }
    override val companionLink: CompanionLink = IosCompanionLink
    override val callAccess: CallAccess = IosCallAccess
    override val weatherAccess: WeatherAccess = location
    override val bluetoothAccess: BluetoothAccess = IosBluetoothAccess
    override val alertPrefs: AlertPrefs = DefaultsAlertPrefs(defaults)
    override val developerRepository: DeveloperRepository = IosDeveloperRepository
    override val weatherRepository: WeatherRepository by lazy {
        DefaultWeatherRepository(
            connection, location, DefaultsKeyValueStore("weather", defaults), location,
            regionUsesFahrenheit = { (NSLocale.currentLocale.objectForKey(NSLocaleCountryCode) as? String) in FAHRENHEIT_REGIONS },
        )
    }

    override val notificationSettings by lazy { LibPebbleNotificationSettings(lib, lib, vibrations = lib, tempMutes = MemoryTempMuteStore()) }
    override val calendarRepository by lazy { LibPebbleCalendarRepository(lib, lib) }
    override val builtInPlugins: com.lazydevs.agate.plugins.BuiltInPlugins by lazy {
        com.lazydevs.agate.plugins.LibPebbleBuiltInPlugins(lib)
    }
    override val appActivityRepository: com.lazydevs.agate.activity.AppActivityRepository by lazy {
        com.lazydevs.agate.activity.LibPebbleAppActivityRepository(lib)
    }
    override val lockerRepository: LockerRepository by lazy { LibPebbleLockerRepository(lib, connection) }
    override val watchSettingsRepository by lazy {
        LibPebbleWatchSettingsRepository(
            lib, lib, lib,
            installedApps = lockerRepository.apps.map { apps -> apps.filter { it.kind == LockerAppKind.Watchapp }.map { ShortcutOption(it.id, it.title) } },
        )
    }
    override val firmwareRepository by lazy { LibPebbleFirmwareRepository(connection) }
    override val phoneSettings by lazy { LibPebblePhoneSettings(lib) }
    override val languageRepository by lazy { LibPebbleLanguageRepository(connection) }
    override val storeRepository by lazy {
        DefaultStoreRepository(
            cacheDir = cacheDir,
            savedSource = { defaults.stringForKey("store_source") },
            saveSource = { defaults.setObject(it, "store_source") },
            connection = connection, locker = lockerRepository,
        )
    }
    override val healthRepository by lazy { LibPebbleHealthRepository(lib, lib, connection) }
    override val contactsRepository by lazy { LibPebbleContactsRepository(lib, lib, granted = { false }, isSupported = false) }

    /** Starts the connection; call once at launch. */
    fun start() {
        // Installs from before these settings keep libpebble3's persisted config; bring it up to
        // date. State restoration only takes effect from the next launch.
        val config = lib.config.value
        val ble = config.bleConfig.forAgateIos()
        if (ble != config.bleConfig) lib.updateConfig(config.copy(bleConfig = ble))
        // Listening before the connection starts, so no battery record arrives unheard.
        batteryHistory
        connection.init()
        // Plugins watchfaces expect from the phone app (complications, weather).
        registerAgatePlugins(lib, weatherRepository.state.map { it.fahrenheit })
        weatherRepository.start(scope)
    }

    private val scope = kotlinx.coroutines.MainScope()

    override val whatsNew: com.lazydevs.agate.whatsnew.WhatsNew by lazy {
        com.lazydevs.agate.whatsnew.WhatsNew(
            DefaultsKeyValueStore(com.lazydevs.agate.whatsnew.WhatsNew.PREFS_NAME, defaults),
            platform.Foundation.NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "",
        )
    }

    override val batteryHistory: BatteryHistory by lazy {
        val support = (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).firstOrNull() as? String)
            ?: cacheDir.toString()
        BatteryHistory(
            connection.heartbeats,
            Path(support, "battery", "heartbeats.bin"),
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Default),
        )
    }
}

/**
 * Writes an uncaught Kotlin exception to the log file before the app ends. Apple's crash report
 * shows where a Kotlin crash ended but not the exception, so 'Share logs' is where it shows up.
 * The app still crashes as before; nothing leaves the phone.
 */
@OptIn(ExperimentalNativeApi::class)
private fun logUncaughtExceptions(writer: FileLogWriter) {
    var previous: ReportUnhandledExceptionHook? = null
    previous = setUnhandledExceptionHook { throwable ->
        writer.log(Severity.Error, "uncaught exception, the app will close", "AgateCrash", throwable)
        previous?.invoke(throwable)
        // With a hook installed, kotlinx.coroutines runs it and carries on; end the app as without one.
        terminateWithUnhandledException(throwable)
    }
}

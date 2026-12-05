package com.lazydevs.gravel.ios

import com.lazydevs.gravel.apps.LibPebbleLockerRepository
import com.lazydevs.gravel.apps.LockerAppKind
import com.lazydevs.gravel.apps.LockerRepository
import com.lazydevs.gravel.calendar.LibPebbleCalendarRepository
import com.lazydevs.gravel.contacts.LibPebbleContactsRepository
import com.lazydevs.gravel.core.GravelConnection
import com.lazydevs.gravel.core.createGravelConnection
import com.lazydevs.gravel.core.forGravelIos
import com.lazydevs.gravel.logging.FileLogWriter
import co.touchlab.kermit.Logger
import com.lazydevs.gravel.firmware.LibPebbleFirmwareRepository
import com.lazydevs.gravel.health.LibPebbleHealthRepository
import com.lazydevs.gravel.language.LibPebbleLanguageRepository
import com.lazydevs.gravel.notifications.LibPebbleNotificationSettings
import com.lazydevs.gravel.settings.LibPebblePhoneSettings
import com.lazydevs.gravel.settings.LibPebbleWatchSettingsRepository
import com.lazydevs.gravel.settings.ShortcutOption
import com.lazydevs.gravel.store.DefaultStoreRepository
import com.lazydevs.gravel.ui.GravelGraph
import com.lazydevs.gravel.notifications.NotificationsStatus
import com.lazydevs.gravel.calendar.CalendarAccess
import com.lazydevs.gravel.voice.VoiceStatus
import com.lazydevs.gravel.companion.CompanionLink
import com.lazydevs.gravel.calls.CallAccess
import com.lazydevs.gravel.weather.WeatherAccess
import com.lazydevs.gravel.connection.BluetoothAccess
import com.lazydevs.gravel.settings.AlertPrefs
import com.lazydevs.gravel.developer.DeveloperRepository
import com.lazydevs.gravel.weather.WeatherRepository
import kotlinx.coroutines.flow.map
import kotlinx.io.files.Path
import com.lazydevs.gravel.util.DefaultsKeyValueStore
import com.lazydevs.gravel.weather.DefaultWeatherRepository
import com.lazydevs.gravel.weather.FAHRENHEIT_REGIONS
import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleCountryCode
import platform.Foundation.currentLocale
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.NSUserDefaults

/** The iOS dependency graph: libpebble3-backed repositories plus the iOS stand-ins. */
class IosGraph : GravelGraph {
    private val cacheDir: Path = Path(
        (NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true).firstOrNull() as? String) ?: "/tmp",
    )
    private val fileLogWriter = FileLogWriter(Path(cacheDir, "logs"))
    internal val logs = IosLogs(fileLogWriter, Path(cacheDir, "logs", "export"))

    init {
        // Capture libpebble3's logs to a rolling file before it logs anything (for 'Share logs').
        Logger.addLogWriter(fileLogWriter)
    }

    override val connection: GravelConnection = createGravelConnection()
    private val lib get() = connection.lib
    private val defaults = NSUserDefaults.standardUserDefaults

    override val notificationsStatus: NotificationsStatus = IosNotificationsStatus
    internal val location = IosLocation()
    override val calendarAccess: CalendarAccess = IosCalendarAccess(lib)
    override val voiceStatus: VoiceStatus = IosVoiceStatus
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
        val ble = config.bleConfig.forGravelIos()
        if (ble != config.bleConfig) lib.updateConfig(config.copy(bleConfig = ble))
        connection.init()
        weatherRepository.start(scope)
    }

    private val scope = kotlinx.coroutines.MainScope()
}

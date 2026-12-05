package com.lazydevs.gravel.di

import android.content.Context
import com.lazydevs.gravel.ui.GravelGraph
import com.lazydevs.gravel.calendar.AndroidCalendarAccess
import com.lazydevs.gravel.apps.LibPebbleLockerRepository
import com.lazydevs.gravel.apps.LockerRepository
import com.lazydevs.gravel.apps.PbwFiles
import com.lazydevs.gravel.calendar.CalendarAccess
import com.lazydevs.gravel.calendar.CalendarRepository
import com.lazydevs.gravel.calendar.LibPebbleCalendarRepository
import com.lazydevs.gravel.calls.AndroidCallAccess
import com.lazydevs.gravel.calls.CallAccess
import com.lazydevs.gravel.settings.PrefsAlertPrefs
import com.lazydevs.gravel.settings.AlertPrefs
import com.lazydevs.gravel.notifications.PrefsTempMuteStore
import com.lazydevs.gravel.weather.OpenWeatherMapInterceptor
import com.lazydevs.gravel.weather.Nominatim
import com.lazydevs.gravel.net.Http
import kotlinx.coroutines.flow.map
import com.lazydevs.gravel.settings.ShortcutOption
import com.lazydevs.gravel.apps.LockerAppKind
import com.lazydevs.gravel.connection.AndroidBluetoothAccess
import com.lazydevs.gravel.connection.BluetoothAccess
import com.lazydevs.gravel.companion.AndroidCompanionLink
import com.lazydevs.gravel.contacts.ContactsRepository
import com.lazydevs.gravel.contacts.LibPebbleContactsRepository
import com.lazydevs.gravel.companion.CompanionLink
import com.lazydevs.gravel.core.GravelConnection
import com.lazydevs.gravel.developer.DeveloperRepository
import com.lazydevs.gravel.firmware.FirmwareRepository
import com.lazydevs.gravel.firmware.GitHubFirmwareSource
import com.lazydevs.gravel.firmware.LibPebbleFirmwareRepository
import com.lazydevs.gravel.health.HealthRepository
import com.lazydevs.gravel.language.LanguageRepository
import com.lazydevs.gravel.language.LibPebbleLanguageRepository
import com.lazydevs.gravel.health.LibPebbleHealthRepository
import com.lazydevs.gravel.settings.LibPebblePhoneSettings
import com.lazydevs.gravel.settings.LibPebbleWatchSettingsRepository
import com.lazydevs.gravel.settings.PhoneSettings
import com.lazydevs.gravel.settings.WatchSettingsRepository
import com.lazydevs.gravel.store.DefaultStoreRepository
import com.lazydevs.gravel.store.StoreRepository
import com.lazydevs.gravel.weather.AndroidWeatherAccess
import com.lazydevs.gravel.weather.DefaultWeatherRepository
import com.lazydevs.gravel.weather.AndroidLocationSource
import com.lazydevs.gravel.weather.FAHRENHEIT_REGIONS
import com.lazydevs.gravel.weather.WeatherAccess
import com.lazydevs.gravel.weather.WeatherRepository
import com.lazydevs.gravel.developer.LibPebbleDeveloperRepository
import com.lazydevs.gravel.logging.FileLogWriter
import com.lazydevs.gravel.logging.LogExporter
import com.lazydevs.gravel.core.voice.SystemSpeechTranscriber
import com.lazydevs.gravel.notifications.AndroidNotificationsStatus
import com.lazydevs.gravel.notifications.LibPebbleNotificationSettings
import com.lazydevs.gravel.notifications.SystemAppClassifier
import com.lazydevs.gravel.notifications.NotificationSettings
import com.lazydevs.gravel.notifications.NotificationsStatus
import com.lazydevs.gravel.voice.AndroidVoiceStatus
import com.lazydevs.gravel.voice.VoicePreferences
import com.lazydevs.gravel.voice.VoiceService
import com.lazydevs.gravel.voice.VoiceSetupNotifier
import com.lazydevs.gravel.voice.VoiceStatus
import com.lazydevs.gravel.R
import io.rebble.libpebblecommon.connection.Calendar
import io.rebble.libpebblecommon.connection.LibPebble
import io.rebble.libpebblecommon.connection.NotificationApps

/**
 * Hand-rolled dependency graph. Gravel is small enough that a DI framework would cost more than it
 * saves; everything here is constructor-injected so each piece stays testable in isolation.
 * Interfaces (e.g. [NotificationsStatus]) sit between features so UI never touches platform APIs.
 */
class AppGraph(context: Context) : GravelGraph {
    private val appContext = context.applicationContext

    override val voiceStatus: VoiceStatus = AndroidVoiceStatus(appContext, VoicePreferences(appContext))

    /** Dictation via the phone's default speech recognizer; texts are localized here, not in core. */
    private val transcriber = SystemSpeechTranscriber(
        context = appContext,
        messages = SystemSpeechTranscriber.Messages(
            androidVersionUnsupported = appContext.getString(R.string.voice_error_android_version),
            noRecognizer = appContext.getString(R.string.voice_error_no_recognizer),
            noDefaultRecognizer = appContext.getString(R.string.voice_error_no_default),
            voiceServiceNotActive = appContext.getString(R.string.voice_error_not_enabled),
        ),
        isVoiceServiceActive = { VoiceService.active.value },
        onSetupNeeded = { VoiceSetupNotifier(appContext).showNoDefaultRecognizer() },
    )

    private val weatherPrefs by lazy { appContext.getSharedPreferences(DefaultWeatherRepository.PREFS_NAME, android.content.Context.MODE_PRIVATE) }
    private val openWeatherMapCompat = OpenWeatherMapInterceptor(
        enabled = { weatherPrefs.getBoolean(DefaultWeatherRepository.KEY_ANSWER_BROKEN, true) },
        realGet = { Http.getWithStatus(it) },
        fetch = { Http.get(it) },
        geocode = { q -> Nominatim.parseSearch(Http.get(Nominatim.searchUrl(q))).firstOrNull() },
        placeName = { lat, lon -> Nominatim.parsePlace(Http.get(Nominatim.url(lat, lon))) },
    )
    override val connection: GravelConnection = GravelConnection(appContext, transcriber, GitHubFirmwareSource(), httpInterceptors = listOf(openWeatherMapCompat))
    override val companionLink: CompanionLink = AndroidCompanionLink(appContext, connection)
    override val notificationsStatus: NotificationsStatus = AndroidNotificationsStatus(appContext)
    override val callAccess: CallAccess = AndroidCallAccess(appContext, connection.lib)
    override val bluetoothAccess: BluetoothAccess = AndroidBluetoothAccess(appContext)
    override val alertPrefs: AlertPrefs by lazy { PrefsAlertPrefs(appContext) }
    override val calendarAccess: CalendarAccess = AndroidCalendarAccess(appContext, connection.lib)

    /** libpebble3's facade, narrowed to the capability each consumer needs (as microPebble binds them). */
    val libPebble: LibPebble get() = connection.lib
    private val notificationApps: NotificationApps get() = connection.lib
    private val calendar: Calendar get() = connection.lib

    /** Library-free repositories the view models depend on (and tests fake). */
    override val notificationSettings: NotificationSettings by lazy { LibPebbleNotificationSettings(notificationApps, libPebble, SystemAppClassifier(appContext), vibrations = libPebble, tempMutes = PrefsTempMuteStore(appContext)) }
    override val calendarRepository: CalendarRepository by lazy { LibPebbleCalendarRepository(calendar, libPebble) }
    override val lockerRepository: LockerRepository by lazy { LibPebbleLockerRepository(libPebble, connection) }
    val pbwFiles: PbwFiles by lazy { PbwFiles(appContext) }
    override val developerRepository: DeveloperRepository by lazy { LibPebbleDeveloperRepository(appContext, connection) }
    override val watchSettingsRepository: WatchSettingsRepository by lazy { LibPebbleWatchSettingsRepository(
            libPebble, libPebble, libPebble,
            installedApps = lockerRepository.apps.map { apps -> apps.filter { it.kind == LockerAppKind.Watchapp }.map { ShortcutOption(it.id, it.title) } },
            noneLabel = appContext.getString(R.string.shortcut_none),
        ) }
    override val firmwareRepository: FirmwareRepository by lazy { LibPebbleFirmwareRepository(connection) }
    override val phoneSettings: PhoneSettings by lazy { LibPebblePhoneSettings(libPebble) }
    override val languageRepository: LanguageRepository by lazy { LibPebbleLanguageRepository(connection) }
    override val weatherAccess: WeatherAccess = AndroidWeatherAccess(appContext)
    override val storeRepository: StoreRepository by lazy { DefaultStoreRepository(
            cacheDir = kotlinx.io.files.Path(appContext.cacheDir.absolutePath),
            savedSource = { appContext.getSharedPreferences("store", android.content.Context.MODE_PRIVATE).getString("source", null) },
            saveSource = { id -> appContext.getSharedPreferences("store", android.content.Context.MODE_PRIVATE).edit().putString("source", id).apply() },
            connection = connection, locker = lockerRepository,
        ) }
    override val weatherRepository: WeatherRepository by lazy {
        DefaultWeatherRepository(
            connection, weatherAccess, com.lazydevs.gravel.util.PrefsKeyValueStore(weatherPrefs), AndroidLocationSource(appContext),
            regionUsesFahrenheit = { java.util.Locale.getDefault().country in FAHRENHEIT_REGIONS },
        )
    }
    override val healthRepository: HealthRepository by lazy { LibPebbleHealthRepository(libPebble, libPebble, connection) }
    override val contactsRepository: ContactsRepository by lazy { LibPebbleContactsRepository(libPebble, libPebble, granted = { appContext.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED }) }

    val fileLogWriter: FileLogWriter = FileLogWriter(kotlinx.io.files.Path(appContext.cacheDir.path, "logs"))
    val logExporter: LogExporter by lazy { LogExporter(appContext, fileLogWriter) }
}

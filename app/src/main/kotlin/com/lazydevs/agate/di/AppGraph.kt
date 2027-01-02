package com.lazydevs.agate.di

import android.content.Context
import com.lazydevs.agate.ui.AgateGraph
import com.lazydevs.agate.calendar.AndroidCalendarAccess
import com.lazydevs.agate.apps.LibPebbleLockerRepository
import com.lazydevs.agate.apps.LockerRepository
import com.lazydevs.agate.apps.PbwFiles
import com.lazydevs.agate.calendar.CalendarAccess
import com.lazydevs.agate.calendar.CalendarRepository
import com.lazydevs.agate.calendar.LibPebbleCalendarRepository
import com.lazydevs.agate.calls.AndroidCallAccess
import com.lazydevs.agate.calls.CallAccess
import com.lazydevs.agate.settings.PrefsAlertPrefs
import com.lazydevs.agate.settings.AlertPrefs
import com.lazydevs.agate.notifications.PrefsTempMuteStore
import com.lazydevs.agate.weather.OpenWeatherMapInterceptor
import com.lazydevs.agate.weather.Nominatim
import com.lazydevs.agate.net.Http
import kotlinx.coroutines.flow.map
import com.lazydevs.agate.settings.ShortcutOption
import com.lazydevs.agate.apps.LockerAppKind
import com.lazydevs.agate.connection.AndroidBluetoothAccess
import com.lazydevs.agate.connection.BluetoothAccess
import com.lazydevs.agate.companion.AndroidCompanionLink
import com.lazydevs.agate.contacts.ContactsRepository
import com.lazydevs.agate.contacts.LibPebbleContactsRepository
import com.lazydevs.agate.companion.CompanionLink
import com.lazydevs.agate.core.AgateConnection
import com.lazydevs.agate.developer.DeveloperRepository
import com.lazydevs.agate.firmware.FirmwareRepository
import com.lazydevs.agate.firmware.GitHubFirmwareSource
import com.lazydevs.agate.firmware.LibPebbleFirmwareRepository
import com.lazydevs.agate.health.HealthRepository
import com.lazydevs.agate.language.LanguageRepository
import com.lazydevs.agate.language.LibPebbleLanguageRepository
import com.lazydevs.agate.health.LibPebbleHealthRepository
import com.lazydevs.agate.settings.LibPebblePhoneSettings
import com.lazydevs.agate.settings.LibPebbleWatchSettingsRepository
import com.lazydevs.agate.settings.PhoneSettings
import com.lazydevs.agate.settings.WatchSettingsRepository
import com.lazydevs.agate.store.DefaultStoreRepository
import com.lazydevs.agate.store.StoreRepository
import com.lazydevs.agate.weather.AndroidWeatherAccess
import com.lazydevs.agate.weather.DefaultWeatherRepository
import com.lazydevs.agate.weather.AndroidLocationSource
import com.lazydevs.agate.weather.FAHRENHEIT_REGIONS
import com.lazydevs.agate.weather.WeatherAccess
import com.lazydevs.agate.weather.WeatherRepository
import com.lazydevs.agate.developer.LibPebbleDeveloperRepository
import com.lazydevs.agate.battery.BatteryHistory
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import com.lazydevs.agate.logging.FileLogWriter
import com.lazydevs.agate.logging.LogExporter
import com.lazydevs.agate.core.voice.SystemSpeechTranscriber
import com.lazydevs.agate.notifications.AndroidNotificationsStatus
import com.lazydevs.agate.notifications.LibPebbleNotificationSettings
import com.lazydevs.agate.notifications.SystemAppClassifier
import com.lazydevs.agate.notifications.NotificationSettings
import com.lazydevs.agate.notifications.NotificationsStatus
import com.lazydevs.agate.voice.AndroidVoiceStatus
import com.lazydevs.agate.voice.VoicePreferences
import com.lazydevs.agate.voice.VoiceService
import com.lazydevs.agate.voice.VoiceSetupNotifier
import com.lazydevs.agate.voice.VoiceStatus
import com.lazydevs.agate.R
import io.rebble.libpebblecommon.connection.Calendar
import io.rebble.libpebblecommon.connection.LibPebble
import io.rebble.libpebblecommon.connection.NotificationApps

/**
 * Hand-rolled dependency graph. Agate is small enough that a DI framework would cost more than it
 * saves; everything here is constructor-injected so each piece stays testable in isolation.
 * Interfaces (e.g. [NotificationsStatus]) sit between features so UI never touches platform APIs.
 */
class AppGraph(context: Context) : AgateGraph {
    private val appContext = context.applicationContext

    private val voicePreferences = VoicePreferences(appContext)
    override val voiceStatus: VoiceStatus = AndroidVoiceStatus(appContext, voicePreferences)
    override val speechRecognizers = com.lazydevs.agate.voice.AndroidSpeechRecognizers(appContext, voicePreferences)

    /** Rebble's subscription dictation, used only when the user picks it and signs in. */
    override val rebbleVoice = com.lazydevs.agate.voice.rebble.RebbleVoice(
        com.lazydevs.agate.util.PrefsKeyValueStore(appContext.getSharedPreferences("rebble", android.content.Context.MODE_PRIVATE)),
        platform = "android",
    )

    /** Dictation via the phone's default speech recognizer; texts are localized here, not in core. */
    private val phoneTranscriber = SystemSpeechTranscriber(
        context = appContext,
        messages = SystemSpeechTranscriber.Messages(
            androidVersionUnsupported = appContext.getString(R.string.voice_error_android_version),
            noRecognizer = appContext.getString(R.string.voice_error_no_recognizer),
            noDefaultRecognizer = appContext.getString(R.string.voice_error_no_default),
            voiceServiceNotActive = appContext.getString(R.string.voice_error_not_enabled),
        ),
        isVoiceServiceActive = { VoiceService.active.value },
        onSetupNeeded = { VoiceSetupNotifier(appContext).showNoDefaultRecognizer() },
        chosenRecognizer = { speechRecognizers.chosenComponent() },
    )
    private val whisperScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    override val whisperModels = com.lazydevs.agate.voice.whisper.WhisperModels(
        kotlinx.io.files.Path(appContext.filesDir.path, "whisper-models"),
        whisperScope,
    )
    private val whisperTranscriber = com.lazydevs.agate.core.voice.WhisperTranscriber(
        engine = com.lazydevs.agate.whisper.AndroidWhisperEngine(),
        model = { com.lazydevs.agate.voice.whisper.WhisperModels.modelIdOf(speechRecognizers.chosen.value)?.let(whisperModels::fileFor) },
        scope = whisperScope,
        threads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4),
    )
    private val transcriber = com.lazydevs.agate.voice.DictationRouter({ speechRecognizers.chosen.value }, phoneTranscriber, rebbleVoice, whisperTranscriber)

    private val weatherPrefs by lazy { appContext.getSharedPreferences(DefaultWeatherRepository.PREFS_NAME, android.content.Context.MODE_PRIVATE) }
    private val openWeatherMapCompat = OpenWeatherMapInterceptor(
        enabled = { weatherPrefs.getBoolean(DefaultWeatherRepository.KEY_ANSWER_BROKEN, true) },
        realGet = { Http.getWithStatus(it) },
        fetch = { Http.get(it) },
        geocode = { q -> Nominatim.parseSearch(Http.get(Nominatim.searchUrl(q))).firstOrNull() },
        placeName = { lat, lon -> Nominatim.parsePlace(Http.get(Nominatim.url(lat, lon))) },
    )
    override val connection: AgateConnection = AgateConnection(appContext, transcriber, GitHubFirmwareSource(), httpInterceptors = listOf(openWeatherMapCompat))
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
    override val builtInPlugins: com.lazydevs.agate.plugins.BuiltInPlugins by lazy {
        com.lazydevs.agate.plugins.LibPebbleBuiltInPlugins(libPebble)
    }
    override val appActivityRepository: com.lazydevs.agate.activity.AppActivityRepository by lazy {
        com.lazydevs.agate.activity.LibPebbleAppActivityRepository(libPebble)
    }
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
    override val batteryHistory: BatteryHistory by lazy {
        BatteryHistory(
            connection.heartbeats,
            kotlinx.io.files.Path(appContext.filesDir.path, "battery", "heartbeats.bin"),
            CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
    }

    override val whatsNew: com.lazydevs.agate.whatsnew.WhatsNew by lazy {
        com.lazydevs.agate.whatsnew.WhatsNew(
            com.lazydevs.agate.util.PrefsKeyValueStore(
                appContext.getSharedPreferences(com.lazydevs.agate.whatsnew.WhatsNew.PREFS_NAME, android.content.Context.MODE_PRIVATE),
            ),
            runCatching { appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName }.getOrNull().orEmpty(),
        )
    }

    override val weatherRepository: WeatherRepository by lazy {
        DefaultWeatherRepository(
            connection, weatherAccess, com.lazydevs.agate.util.PrefsKeyValueStore(weatherPrefs), AndroidLocationSource(appContext),
            regionUsesFahrenheit = { java.util.Locale.getDefault().country in FAHRENHEIT_REGIONS },
        )
    }
    override val healthRepository: HealthRepository by lazy { LibPebbleHealthRepository(libPebble, libPebble, connection) }
    override val contactsRepository: ContactsRepository by lazy { LibPebbleContactsRepository(libPebble, libPebble, granted = { appContext.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED }) }

    val fileLogWriter: FileLogWriter = FileLogWriter(kotlinx.io.files.Path(appContext.cacheDir.path, "logs"))
    val logExporter: LogExporter by lazy { LogExporter(appContext, fileLogWriter) }
}

package com.lazydevs.agate.ui

import com.lazydevs.agate.apps.LockerRepository
import com.lazydevs.agate.calendar.CalendarAccess
import com.lazydevs.agate.calendar.CalendarRepository
import com.lazydevs.agate.calls.CallAccess
import com.lazydevs.agate.companion.CompanionLink
import com.lazydevs.agate.connection.BluetoothAccess
import com.lazydevs.agate.contacts.ContactsRepository
import com.lazydevs.agate.core.WatchRepository
import com.lazydevs.agate.developer.DeveloperRepository
import com.lazydevs.agate.firmware.FirmwareRepository
import com.lazydevs.agate.health.HealthRepository
import com.lazydevs.agate.language.LanguageRepository
import com.lazydevs.agate.notifications.NotificationSettings
import com.lazydevs.agate.notifications.NotificationsStatus
import com.lazydevs.agate.settings.AlertPrefs
import com.lazydevs.agate.settings.PhoneSettings
import com.lazydevs.agate.settings.WatchSettingsRepository
import com.lazydevs.agate.activity.AppActivityRepository
import com.lazydevs.agate.battery.BatteryHistory
import com.lazydevs.agate.store.StoreRepository
import com.lazydevs.agate.whatsnew.WhatsNew
import com.lazydevs.agate.voice.VoiceStatus
import com.lazydevs.agate.weather.WeatherAccess
import com.lazydevs.agate.weather.WeatherRepository

/** Everything the screens need, built by each platform's app. */
interface AgateGraph {
    val connection: WatchRepository
    val notificationsStatus: NotificationsStatus
    val calendarAccess: CalendarAccess
    val voiceStatus: VoiceStatus
    val speechRecognizers: com.lazydevs.agate.voice.SpeechRecognizers
    val rebbleVoice: com.lazydevs.agate.voice.rebble.RebbleVoice
    /** Agate's own on-device models; null where Whisper isn't built in. */
    val whisperModels: com.lazydevs.agate.voice.whisper.WhisperModels?
    val companionLink: CompanionLink
    val callAccess: CallAccess
    val weatherAccess: WeatherAccess
    val bluetoothAccess: BluetoothAccess
    val alertPrefs: AlertPrefs
    val notificationSettings: NotificationSettings
    val calendarRepository: CalendarRepository
    val lockerRepository: LockerRepository
    val developerRepository: DeveloperRepository
    val watchSettingsRepository: WatchSettingsRepository
    val firmwareRepository: FirmwareRepository
    val phoneSettings: PhoneSettings
    val languageRepository: LanguageRepository
    val storeRepository: StoreRepository
    val weatherRepository: WeatherRepository
    val healthRepository: HealthRepository
    val contactsRepository: ContactsRepository
    /** The watch's hourly battery records; start it before the connection so none are missed. */
    val batteryHistory: BatteryHistory
    val whatsNew: WhatsNew
    val appActivityRepository: AppActivityRepository
    val builtInPlugins: com.lazydevs.agate.plugins.BuiltInPlugins
}

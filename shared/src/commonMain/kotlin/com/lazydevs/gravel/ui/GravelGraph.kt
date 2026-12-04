package com.lazydevs.gravel.ui

import com.lazydevs.gravel.apps.LockerRepository
import com.lazydevs.gravel.calendar.CalendarAccess
import com.lazydevs.gravel.calendar.CalendarRepository
import com.lazydevs.gravel.calls.CallAccess
import com.lazydevs.gravel.companion.CompanionLink
import com.lazydevs.gravel.connection.BluetoothAccess
import com.lazydevs.gravel.contacts.ContactsRepository
import com.lazydevs.gravel.core.WatchRepository
import com.lazydevs.gravel.developer.DeveloperRepository
import com.lazydevs.gravel.firmware.FirmwareRepository
import com.lazydevs.gravel.health.HealthRepository
import com.lazydevs.gravel.language.LanguageRepository
import com.lazydevs.gravel.notifications.NotificationSettings
import com.lazydevs.gravel.notifications.NotificationsStatus
import com.lazydevs.gravel.settings.AlertPrefs
import com.lazydevs.gravel.settings.PhoneSettings
import com.lazydevs.gravel.settings.WatchSettingsRepository
import com.lazydevs.gravel.store.StoreRepository
import com.lazydevs.gravel.voice.VoiceStatus
import com.lazydevs.gravel.weather.WeatherAccess
import com.lazydevs.gravel.weather.WeatherRepository

/** Everything the screens need, built by each platform's app. */
interface GravelGraph {
    val connection: WatchRepository
    val notificationsStatus: NotificationsStatus
    val calendarAccess: CalendarAccess
    val voiceStatus: VoiceStatus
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
}

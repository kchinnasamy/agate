package com.lazydevs.agate.ui.search

import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import com.lazydevs.agate.res.*
import com.lazydevs.agate.ui.navigation.AppOptionsRoute
import com.lazydevs.agate.ui.navigation.AppsRoute
import com.lazydevs.agate.ui.navigation.CalendarRoute
import com.lazydevs.agate.ui.navigation.CallsRoute
import com.lazydevs.agate.ui.navigation.ContactsRoute
import com.lazydevs.agate.ui.navigation.DeveloperRoute
import com.lazydevs.agate.ui.navigation.FirmwareRoute
import com.lazydevs.agate.ui.navigation.AppActivityRoute
import com.lazydevs.agate.ui.navigation.BatteryRoute
import com.lazydevs.agate.ui.navigation.BuiltInPluginsRoute
import com.lazydevs.agate.ui.navigation.DictationRoute
import com.lazydevs.agate.ui.navigation.DataUsageRoute
import com.lazydevs.agate.ui.navigation.RecentNotificationsRoute
import com.lazydevs.agate.ui.navigation.PermissionUseRoute
import com.lazydevs.agate.ui.navigation.HealthRoute
import com.lazydevs.agate.ui.navigation.LanguageRoute
import com.lazydevs.agate.ui.navigation.NotificationAppsRoute
import com.lazydevs.agate.ui.navigation.NotificationOptionsRoute
import com.lazydevs.agate.ui.navigation.QuickRepliesRoute
import com.lazydevs.agate.ui.navigation.StoreRoute
import com.lazydevs.agate.ui.navigation.VibePatternsRoute
import com.lazydevs.agate.ui.navigation.WatchSettingsRoute
import com.lazydevs.agate.ui.navigation.WatchesRoute
import com.lazydevs.agate.ui.navigation.WeatherRoute

/** Every screen and phone-side setting, in the words the UI uses. Watch preferences and apps are added live. */
object SearchCatalogue {
    suspend fun build(): List<SearchEntry> {
        suspend fun s(id: StringResource) = getString(id)
        val watch = s(Res.string.tab_watch)
        val phone = s(Res.string.tab_phone)
        val apps = s(Res.string.tab_apps)
        val more = s(Res.string.tab_more)
        val notif = "$phone › ${s(Res.string.notification_apps_title)}"
        val notifMore = "$notif › ${s(Res.string.notification_options_title)}"
        val settings = "$watch › ${s(Res.string.watch_settings_title)}"
        val appOpts = "$apps › ${s(Res.string.app_options_title)}"
        val weather = "$phone › ${s(Res.string.weather_title)}"
        val health = "$watch › ${s(Res.string.health_title)}"
        val calls = "$phone › ${s(Res.string.calls_title)}"
        return listOf(
            SearchEntry(s(Res.string.home_manage_watches), watch, WatchesRoute, "pair connect forget bluetooth scan"),
            SearchEntry(s(Res.string.action_rename), "$watch › ${s(Res.string.home_manage_watches)}", WatchesRoute, "nickname name watch"),
            SearchEntry(s(Res.string.action_screenshot), "$watch › ${s(Res.string.home_manage_watches)}", WatchesRoute, "screen capture picture"),
            SearchEntry(s(Res.string.watch_settings_title), watch, WatchSettingsRoute, "backlight quiet time vibration display"),
            SearchEntry(s(Res.string.vibe_patterns_title), settings, VibePatternsRoute, "vibration custom pattern"),
            SearchEntry(s(Res.string.language_packs), settings, LanguageRoute, "language translation font"),
            SearchEntry(s(Res.string.watch_settings_reset), settings, WatchSettingsRoute, "defaults"),
            SearchEntry(s(Res.string.alert_full_charge), settings, WatchSettingsRoute, "battery charged notification"),
            SearchEntry(s(Res.string.firmware_title), watch, FirmwareRoute, "pebbleos update pbz version"),
            SearchEntry(s(Res.string.health_title), watch, HealthRoute, "steps sleep heart rate"),
            SearchEntry(s(Res.string.battery_title), watch, BatteryRoute, "charge drain power usage watchface"),
            SearchEntry(s(Res.string.permission_use_title), apps, PermissionUseRoute, "privacy internet timeline notifications access"),
            SearchEntry(s(Res.string.recent_notifications_title), s(Res.string.notification_apps_title), RecentNotificationsRoute, "history log sent muted filtered why"),
            SearchEntry(s(Res.string.dictation_title), s(Res.string.tab_phone), DictationRoute, "voice speech recognizer whisper wristotle transcription microphone"),
            SearchEntry(s(Res.string.builtin_plugins_title), apps, BuiltInPluginsRoute, "plugin music weather calendar phone watch settings disable turn off"),
            SearchEntry(s(Res.string.data_usage_title), apps, DataUsageRoute, "network traffic internet websites mobile data bytes"),
            SearchEntry(s(Res.string.activity_title), apps, AppActivityRoute, "plugin actions log history watch settings"),
            SearchEntry(s(Res.string.health_tracking), health, HealthRoute, "activity"),
            SearchEntry(s(Res.string.health_hr_interval), health, HealthRoute, "heart rate monitoring interval"),
            SearchEntry(s(Res.string.health_units), health, HealthRoute, "metric imperial miles km"),
            SearchEntry(s(Res.string.health_height), health, HealthRoute, "profile"),
            SearchEntry(s(Res.string.health_weight), health, HealthRoute, "profile"),
            SearchEntry(s(Res.string.health_age), health, HealthRoute, "profile birth year"),
            SearchEntry(s(Res.string.notification_apps_title), phone, NotificationAppsRoute, "apps channels mute"),
            SearchEntry(s(Res.string.notification_apps_send_all), notif, NotificationAppsRoute, "send notifications watch"),
            SearchEntry(s(Res.string.notification_apps_respect_dnd), notif, NotificationAppsRoute, "do not disturb dnd"),
            SearchEntry(s(Res.string.notification_apps_skip_progress), notif, NotificationAppsRoute, "progress download"),
            SearchEntry(s(Res.string.notification_options_mute_sounds), notifMore, NotificationOptionsRoute, "silence phone sounds"),
            SearchEntry(s(Res.string.notification_options_images), notifMore, NotificationOptionsRoute, "pictures photos"),
            SearchEntry(s(Res.string.notification_options_android_vibes), notifMore, NotificationOptionsRoute, "vibration pattern app"),
            SearchEntry(s(Res.string.notification_options_new_apps), notifMore, NotificationOptionsRoute, "default enabled"),
            SearchEntry(s(Res.string.notification_options_hide_logs), notifMore, NotificationOptionsRoute, "privacy logs obfuscate"),
            SearchEntry(s(Res.string.quick_replies_title), notifMore, QuickRepliesRoute, "canned responses reply"),
            SearchEntry(s(Res.string.contacts_title), notif, ContactsRoute, "people mute priority starred"),
            SearchEntry(s(Res.string.calendar_title), phone, CalendarRoute, "events timeline"),
            SearchEntry(s(Res.string.calendar_reminders), "$phone › ${s(Res.string.calendar_title)}", CalendarRoute, "reminder"),
            SearchEntry(s(Res.string.calendar_pins), "$phone › ${s(Res.string.calendar_title)}", CalendarRoute, "timeline pins"),
            SearchEntry(s(Res.string.calendar_declined), "$phone › ${s(Res.string.calendar_title)}", CalendarRoute, "declined events"),
            SearchEntry(s(Res.string.calendar_colors), "$phone › ${s(Res.string.calendar_title)}", CalendarRoute, "colours"),
            SearchEntry(s(Res.string.calls_title), phone, CallsRoute, "phone calls answer decline"),
            SearchEntry(s(Res.string.calls_mute_ringer), calls, CallsRoute, "ringer silence"),
            SearchEntry(s(Res.string.calls_speaker), calls, CallsRoute, "speakerphone"),
            SearchEntry(s(Res.string.weather_title), phone, WeatherRoute, "forecast temperature"),
            SearchEntry(s(Res.string.weather_locations), weather, WeatherRoute, "places city location"),
            SearchEntry(s(Res.string.weather_refresh_interval), weather, WeatherRoute, "update interval"),
            SearchEntry(s(Res.string.weather_answer_broken), weather, WeatherRoute, "openweathermap watchface broken api key"),
            SearchEntry(s(Res.string.apps_title), apps, AppsRoute, "watchfaces watchapps locker install"),
            SearchEntry(s(Res.string.store_title), apps, StoreRoute, "browse download watchface"),
            SearchEntry(s(Res.string.apps_check_updates), apps, AppsRoute, "app updates"),
            SearchEntry(s(Res.string.app_options_title), apps, AppOptionsRoute, "music options"),
            SearchEntry(s(Res.string.app_options_faces_recent), appOpts, AppOptionsRoute, "order watchfaces recent"),
            SearchEntry(s(Res.string.app_options_music_seek), appOpts, AppOptionsRoute, "music skip seek"),
            SearchEntry(s(Res.string.app_options_music_paused), appOpts, AppOptionsRoute, "music paused"),
            SearchEntry(s(Res.string.app_options_preload), appOpts, AppOptionsRoute, "download updates background"),
            SearchEntry(s(Res.string.app_options_wifi_only), appOpts, AppOptionsRoute, "wifi mobile data"),
            SearchEntry(s(Res.string.backup_export), appOpts, AppOptionsRoute, "backup export app list"),
            SearchEntry(s(Res.string.backup_restore), appOpts, AppOptionsRoute, "backup restore import"),
            SearchEntry(s(Res.string.developer_title), more, DeveloperRoute, "logs diagnostics debug"),
        )
    }
}

package com.lazydevs.gravel.ui.search

import android.content.Context
import com.lazydevs.gravel.R
import com.lazydevs.gravel.ui.navigation.AppOptionsRoute
import com.lazydevs.gravel.ui.navigation.AppsRoute
import com.lazydevs.gravel.ui.navigation.CalendarRoute
import com.lazydevs.gravel.ui.navigation.CallsRoute
import com.lazydevs.gravel.ui.navigation.ContactsRoute
import com.lazydevs.gravel.ui.navigation.DeveloperRoute
import com.lazydevs.gravel.ui.navigation.FirmwareRoute
import com.lazydevs.gravel.ui.navigation.HealthRoute
import com.lazydevs.gravel.ui.navigation.LanguageRoute
import com.lazydevs.gravel.ui.navigation.NotificationAppsRoute
import com.lazydevs.gravel.ui.navigation.NotificationOptionsRoute
import com.lazydevs.gravel.ui.navigation.QuickRepliesRoute
import com.lazydevs.gravel.ui.navigation.StoreRoute
import com.lazydevs.gravel.ui.navigation.VibePatternsRoute
import com.lazydevs.gravel.ui.navigation.WatchSettingsRoute
import com.lazydevs.gravel.ui.navigation.WatchesRoute
import com.lazydevs.gravel.ui.navigation.WeatherRoute

/** Every screen and phone-side setting, in the words the UI uses. Watch preferences and apps are added live. */
object SearchCatalogue {
    fun build(c: Context): List<SearchEntry> {
        fun s(id: Int) = c.getString(id)
        val watch = s(R.string.tab_watch)
        val phone = s(R.string.tab_phone)
        val apps = s(R.string.tab_apps)
        val more = s(R.string.tab_more)
        val notif = "$phone › ${s(R.string.notification_apps_title)}"
        val notifMore = "$notif › ${s(R.string.notification_options_title)}"
        val settings = "$watch › ${s(R.string.watch_settings_title)}"
        val appOpts = "$apps › ${s(R.string.app_options_title)}"
        val weather = "$phone › ${s(R.string.weather_title)}"
        val health = "$watch › ${s(R.string.health_title)}"
        val calls = "$phone › ${s(R.string.calls_title)}"
        return listOf(
            SearchEntry(s(R.string.home_manage_watches), watch, WatchesRoute, "pair connect forget bluetooth scan"),
            SearchEntry(s(R.string.action_rename), "$watch › ${s(R.string.home_manage_watches)}", WatchesRoute, "nickname name watch"),
            SearchEntry(s(R.string.action_screenshot), "$watch › ${s(R.string.home_manage_watches)}", WatchesRoute, "screen capture picture"),
            SearchEntry(s(R.string.watch_settings_title), watch, WatchSettingsRoute, "backlight quiet time vibration display"),
            SearchEntry(s(R.string.vibe_patterns_title), settings, VibePatternsRoute, "vibration custom pattern"),
            SearchEntry(s(R.string.language_packs), settings, LanguageRoute, "language translation font"),
            SearchEntry(s(R.string.watch_settings_reset), settings, WatchSettingsRoute, "defaults"),
            SearchEntry(s(R.string.alert_full_charge), settings, WatchSettingsRoute, "battery charged notification"),
            SearchEntry(s(R.string.firmware_title), watch, FirmwareRoute, "pebbleos update pbz version"),
            SearchEntry(s(R.string.health_title), watch, HealthRoute, "steps sleep heart rate"),
            SearchEntry(s(R.string.health_tracking), health, HealthRoute, "activity"),
            SearchEntry(s(R.string.health_hr_interval), health, HealthRoute, "heart rate monitoring interval"),
            SearchEntry(s(R.string.health_units), health, HealthRoute, "metric imperial miles km"),
            SearchEntry(s(R.string.health_height), health, HealthRoute, "profile"),
            SearchEntry(s(R.string.health_weight), health, HealthRoute, "profile"),
            SearchEntry(s(R.string.health_age), health, HealthRoute, "profile birth year"),
            SearchEntry(s(R.string.notification_apps_title), phone, NotificationAppsRoute, "apps channels mute"),
            SearchEntry(s(R.string.notification_apps_send_all), notif, NotificationAppsRoute, "send notifications watch"),
            SearchEntry(s(R.string.notification_apps_respect_dnd), notif, NotificationAppsRoute, "do not disturb dnd"),
            SearchEntry(s(R.string.notification_apps_skip_progress), notif, NotificationAppsRoute, "progress download"),
            SearchEntry(s(R.string.notification_options_mute_sounds), notifMore, NotificationOptionsRoute, "silence phone sounds"),
            SearchEntry(s(R.string.notification_options_images), notifMore, NotificationOptionsRoute, "pictures photos"),
            SearchEntry(s(R.string.notification_options_android_vibes), notifMore, NotificationOptionsRoute, "vibration pattern app"),
            SearchEntry(s(R.string.notification_options_new_apps), notifMore, NotificationOptionsRoute, "default enabled"),
            SearchEntry(s(R.string.notification_options_hide_logs), notifMore, NotificationOptionsRoute, "privacy logs obfuscate"),
            SearchEntry(s(R.string.quick_replies_title), notifMore, QuickRepliesRoute, "canned responses reply"),
            SearchEntry(s(R.string.contacts_title), notif, ContactsRoute, "people mute priority starred"),
            SearchEntry(s(R.string.calendar_title), phone, CalendarRoute, "events timeline"),
            SearchEntry(s(R.string.calendar_reminders), "$phone › ${s(R.string.calendar_title)}", CalendarRoute, "reminder"),
            SearchEntry(s(R.string.calendar_pins), "$phone › ${s(R.string.calendar_title)}", CalendarRoute, "timeline pins"),
            SearchEntry(s(R.string.calendar_declined), "$phone › ${s(R.string.calendar_title)}", CalendarRoute, "declined events"),
            SearchEntry(s(R.string.calendar_colors), "$phone › ${s(R.string.calendar_title)}", CalendarRoute, "colours"),
            SearchEntry(s(R.string.calls_title), phone, CallsRoute, "phone calls answer decline"),
            SearchEntry(s(R.string.calls_mute_ringer), calls, CallsRoute, "ringer silence"),
            SearchEntry(s(R.string.calls_speaker), calls, CallsRoute, "speakerphone"),
            SearchEntry(s(R.string.weather_title), phone, WeatherRoute, "forecast temperature"),
            SearchEntry(s(R.string.weather_locations), weather, WeatherRoute, "places city location"),
            SearchEntry(s(R.string.weather_refresh_interval), weather, WeatherRoute, "update interval"),
            SearchEntry(s(R.string.weather_answer_broken), weather, WeatherRoute, "openweathermap watchface broken api key"),
            SearchEntry(s(R.string.apps_title), apps, AppsRoute, "watchfaces watchapps locker install"),
            SearchEntry(s(R.string.store_title), apps, StoreRoute, "browse download watchface"),
            SearchEntry(s(R.string.apps_check_updates), apps, AppsRoute, "app updates"),
            SearchEntry(s(R.string.app_options_title), apps, AppOptionsRoute, "music options"),
            SearchEntry(s(R.string.app_options_faces_recent), appOpts, AppOptionsRoute, "order watchfaces recent"),
            SearchEntry(s(R.string.app_options_music_seek), appOpts, AppOptionsRoute, "music skip seek"),
            SearchEntry(s(R.string.app_options_music_paused), appOpts, AppOptionsRoute, "music paused"),
            SearchEntry(s(R.string.app_options_preload), appOpts, AppOptionsRoute, "download updates background"),
            SearchEntry(s(R.string.app_options_wifi_only), appOpts, AppOptionsRoute, "wifi mobile data"),
            SearchEntry(s(R.string.backup_export), appOpts, AppOptionsRoute, "backup export app list"),
            SearchEntry(s(R.string.backup_restore), appOpts, AppOptionsRoute, "backup restore import"),
            SearchEntry(s(R.string.developer_title), more, DeveloperRoute, "logs diagnostics debug"),
        )
    }
}

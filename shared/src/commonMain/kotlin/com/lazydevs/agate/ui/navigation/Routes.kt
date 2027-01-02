package com.lazydevs.agate.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Navigation 3 back-stack keys. Serializable so the stack survives process death. */
@Serializable
data object HomeRoute : NavKey

@Serializable
data object NotificationAppsRoute : NavKey

@Serializable
data object CalendarRoute : NavKey

@Serializable
data class NotificationAppDetailRoute(val packageName: String) : NavKey

@Serializable
data object WatchesRoute : NavKey

@Serializable
data object AppsRoute : NavKey

@Serializable
data class ConfigRoute(val appId: String, val title: String) : NavKey

@Serializable
data object DeveloperRoute : NavKey

@Serializable
data object WatchSettingsRoute : NavKey

@Serializable
data object FirmwareRoute : NavKey

@Serializable
data object WeatherRoute : NavKey

@Serializable
data object StoreRoute : NavKey

@Serializable
data class StoreCollectionRoute(val title: String, val url: String) : NavKey

@Serializable
data class StoreAppRoute(val id: String) : NavKey

@Serializable
data object HealthRoute : NavKey

@Serializable
data object BatteryRoute : NavKey

@Serializable
data object AppActivityRoute : NavKey

@Serializable
data object PermissionUseRoute : NavKey

@Serializable
data object DataUsageRoute : NavKey

@Serializable
data object RecentNotificationsRoute : NavKey

@Serializable
data object BuiltInPluginsRoute : NavKey

@Serializable
data object DictationRoute : NavKey

@Serializable
data object QuickRepliesRoute : NavKey

@Serializable
data object ContactsRoute : NavKey

@Serializable
data object VibePatternsRoute : NavKey

@Serializable
data object NotificationOptionsRoute : NavKey

@Serializable
data object CallsRoute : NavKey

@Serializable
data object AppOptionsRoute : NavKey

@Serializable
data object LanguageRoute : NavKey

@Serializable
data object SearchRoute : NavKey

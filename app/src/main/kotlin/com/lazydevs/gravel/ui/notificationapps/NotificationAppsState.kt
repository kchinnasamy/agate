package com.lazydevs.gravel.ui.notificationapps

data class NotificationAppsState(
    val loading: Boolean = true,
    val sendNotifications: Boolean = true,
    val respectDoNotDisturb: Boolean = false,
    val query: String = "",
    val apps: List<AppRow> = emptyList(),
) {
    val filteredApps: List<AppRow>
        get() = if (query.isBlank()) apps else apps.filter { it.name.contains(query.trim(), ignoreCase = true) }
}

/** One installed app as the list shows it. [enabled] is libpebble3's MuteState != Always. */
data class AppRow(
    val packageName: String,
    val name: String,
    val enabled: Boolean,
    val notificationCount: Int,
)

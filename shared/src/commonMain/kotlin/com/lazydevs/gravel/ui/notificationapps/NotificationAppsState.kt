package com.lazydevs.gravel.ui.notificationapps

import com.lazydevs.gravel.notifications.AppRow

enum class AppSort { Name, Count, Recent }

data class NotificationAppsState(
    val loading: Boolean = true,
    val sendNotifications: Boolean = true,
    val respectDoNotDisturb: Boolean = false,
    val skipProgress: Boolean = true,
    val query: String = "",
    val apps: List<AppRow> = emptyList(),
    val showSystem: Boolean = false,
    val sort: AppSort = AppSort.Name,
) {
    /** System apps stay hidden unless asked for, except ones that have actually notified. */
    val filteredApps: List<AppRow>
        get() = apps
            .filter { showSystem || !it.system || it.notificationCount > 0 }
            .filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
            .sortedWith(
                when (sort) {
                    AppSort.Name -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                    AppSort.Count -> compareByDescending<AppRow> { it.notificationCount }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                    AppSort.Recent -> compareByDescending<AppRow> { it.lastNotified }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                },
            )

    val hiddenSystemCount: Int
        get() = if (showSystem) 0 else apps.count { it.system && it.notificationCount == 0 }
}

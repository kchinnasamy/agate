package com.lazydevs.gravel.ui.notificationapps

import com.lazydevs.gravel.notifications.AppRow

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

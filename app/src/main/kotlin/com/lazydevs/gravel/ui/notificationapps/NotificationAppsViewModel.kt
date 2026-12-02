package com.lazydevs.gravel.ui.notificationapps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.rebble.libpebblecommon.connection.LibPebble
import io.rebble.libpebblecommon.connection.NotificationApps
import io.rebble.libpebblecommon.database.entity.MuteState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Per-app notification forwarding. libpebble3 owns the app list (populated from the notification
 * listener) and the mute state; this just maps it to rows and writes toggles back.
 */
class NotificationAppsViewModel(
    private val notificationApps: NotificationApps,
    private val libPebble: LibPebble,
) : ViewModel() {

    private val query = MutableStateFlow("")

    val state: StateFlow<NotificationAppsState> = combine(
        notificationApps.notificationApps(),
        libPebble.config,
        query,
    ) { apps, config, query ->
        NotificationAppsState(
            loading = false,
            sendNotifications = config.notificationConfig.sendNotifications,
            respectDoNotDisturb = config.notificationConfig.respectDoNotDisturb,
            query = query,
            apps = apps.map {
                AppRow(
                    packageName = it.app.packageName,
                    name = it.app.name,
                    enabled = it.app.muteState != MuteState.Always,
                    notificationCount = it.count,
                )
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationAppsState())

    fun setQuery(text: String) {
        query.value = text
    }

    fun setAppEnabled(packageName: String, enabled: Boolean) {
        notificationApps.updateNotificationAppMuteState(
            packageName,
            if (enabled) MuteState.Never else MuteState.Always,
        )
    }

    fun setSendNotifications(send: Boolean) = updateNotificationConfig { copy(sendNotifications = send) }

    fun setRespectDoNotDisturb(respect: Boolean) = updateNotificationConfig { copy(respectDoNotDisturb = respect) }

    private inline fun updateNotificationConfig(
        change: io.rebble.libpebblecommon.NotificationConfig.() -> io.rebble.libpebblecommon.NotificationConfig,
    ) {
        val current = libPebble.config.value
        libPebble.updateConfig(current.copy(notificationConfig = current.notificationConfig.change()))
    }
}

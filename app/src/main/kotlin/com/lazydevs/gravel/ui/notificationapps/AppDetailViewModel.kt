package com.lazydevs.gravel.ui.notificationapps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.rebble.libpebblecommon.connection.NotificationApps
import io.rebble.libpebblecommon.database.entity.MuteState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** One app's notification settings: on/off, per-channel on/off, duplicates, images. */
class AppDetailViewModel(
    private val packageName: String,
    private val notificationApps: NotificationApps,
) : ViewModel() {

    private val onlyNotified = MutableStateFlow(false)

    val state: StateFlow<AppDetailState> = combine(
        notificationApps.notificationApps(),
        notificationApps.notificationAppChannelCounts(packageName),
        onlyNotified,
    ) { apps, counts, notifiedOnly ->
        val app = apps.firstOrNull { it.app.packageName == packageName }?.app
            ?: return@combine AppDetailState(loading = false, packageName = packageName)
        val countById = counts.associate { it.channelId to it.count }
        AppDetailState(
            loading = false,
            packageName = packageName,
            name = app.name,
            enabled = app.muteState != MuteState.Always,
            allowDuplicates = app.allowDuplicates,
            sendImages = app.sendImages,
            onlyNotified = notifiedOnly,
            groups = app.channelGroups.map { group ->
                ChannelGroupRow(
                    id = group.id,
                    name = group.name,
                    channels = group.channels.map {
                        ChannelRow(it.id, it.name, it.muteState != MuteState.Always, countById[it.id] ?: 0)
                    },
                )
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppDetailState(packageName = packageName))

    fun setEnabled(enabled: Boolean) =
        notificationApps.updateNotificationAppMuteState(packageName, if (enabled) MuteState.Never else MuteState.Always)

    fun setChannelEnabled(channelId: String, enabled: Boolean) =
        notificationApps.updateNotificationChannelMuteState(packageName, channelId, if (enabled) MuteState.Never else MuteState.Always)

    fun setAllowDuplicates(allow: Boolean) = notificationApps.updateNotificationAppAllowDuplicates(packageName, allow)

    fun setSendImages(send: Boolean) = notificationApps.updateNotificationAppSendImages(packageName, send)

    fun setOnlyNotified(value: Boolean) {
        onlyNotified.value = value
    }
}

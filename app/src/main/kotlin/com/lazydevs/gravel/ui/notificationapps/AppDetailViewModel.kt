package com.lazydevs.gravel.ui.notificationapps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.notifications.NotificationSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** One app's notification settings: on/off, per-channel on/off, duplicates, images. */
class AppDetailViewModel(
    private val packageName: String,
    private val settings: NotificationSettings,
) : ViewModel() {

    private val onlyNotified = MutableStateFlow(false)

    val state: StateFlow<AppDetailState> = combine(settings.channels(packageName), onlyNotified) { app, notifiedOnly ->
        if (app == null) AppDetailState(loading = false, packageName = packageName)
        else AppDetailState(
            loading = false,
            packageName = packageName,
            name = app.name,
            enabled = app.enabled,
            allowDuplicates = app.allowDuplicates,
            sendImages = app.sendImages,
            onlyNotified = notifiedOnly,
            groups = app.groups,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppDetailState(packageName = packageName))

    fun setEnabled(enabled: Boolean) = settings.setAppEnabled(packageName, enabled)
    fun setChannelEnabled(channelId: String, enabled: Boolean) = settings.setChannelEnabled(packageName, channelId, enabled)
    fun setAllowDuplicates(allow: Boolean) = settings.setAllowDuplicates(packageName, allow)
    fun setSendImages(send: Boolean) = settings.setSendImages(packageName, send)

    fun setOnlyNotified(value: Boolean) {
        onlyNotified.value = value
    }
}

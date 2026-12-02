package com.lazydevs.gravel.ui.notificationapps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.notifications.MuteRule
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

    val state: StateFlow<AppDetailState> = combine(settings.channels(packageName), onlyNotified, settings.rules(packageName)) { app, notifiedOnly, rules ->
        if (app == null) AppDetailState(loading = false, packageName = packageName, rules = rules)
        else AppDetailState(
            loading = false,
            packageName = packageName,
            name = app.name,
            enabled = app.enabled,
            allowDuplicates = app.allowDuplicates,
            sendImages = app.sendImages,
            onlyNotified = notifiedOnly,
            groups = app.groups,
            rules = rules,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppDetailState(packageName = packageName))

    fun setEnabled(enabled: Boolean) = settings.setAppEnabled(packageName, enabled)
    fun setChannelEnabled(channelId: String, enabled: Boolean) = settings.setChannelEnabled(packageName, channelId, enabled)
    fun setAllowDuplicates(allow: Boolean) = settings.setAllowDuplicates(packageName, allow)
    fun setSendImages(send: Boolean) = settings.setSendImages(packageName, send)
    fun addRule(rule: MuteRule) = settings.addRule(packageName, rule)
    fun deleteRule(rule: MuteRule) = settings.deleteRule(packageName, rule)

    fun setOnlyNotified(value: Boolean) {
        onlyNotified.value = value
    }
}

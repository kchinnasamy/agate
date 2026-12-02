package com.lazydevs.gravel.ui.notificationapps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.notifications.NotificationSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Per-app notification forwarding; libpebble3 owns the list and the state, this maps and writes back. */
class NotificationAppsViewModel(private val settings: NotificationSettings) : ViewModel() {

    private val query = MutableStateFlow("")
    private val showSystem = MutableStateFlow(false)
    private val sort = MutableStateFlow(AppSort.Name)

    val state: StateFlow<NotificationAppsState> = combine(settings.apps, settings.prefs, query, showSystem, sort) { apps, prefs, q, sys, order ->
        NotificationAppsState(
            loading = false,
            sendNotifications = prefs.sendNotifications,
            respectDoNotDisturb = prefs.respectDoNotDisturb,
            skipProgress = prefs.skipProgress,
            query = q,
            apps = apps,
            showSystem = sys,
            sort = order,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationAppsState())

    fun setQuery(text: String) {
        query.value = text
    }

    fun setShowSystem(show: Boolean) {
        showSystem.value = show
    }

    fun setSort(order: AppSort) {
        sort.value = order
    }

    fun setAppEnabled(packageName: String, enabled: Boolean) = settings.setAppEnabled(packageName, enabled)
    fun setSendNotifications(send: Boolean) = settings.setSendNotifications(send)
    fun setRespectDoNotDisturb(respect: Boolean) = settings.setRespectDoNotDisturb(respect)
    fun setSkipProgress(skip: Boolean) = settings.setSkipProgress(skip)
}

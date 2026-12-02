package com.lazydevs.gravel.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.calendar.CalendarAccess
import com.lazydevs.gravel.core.GravelConnection
import com.lazydevs.gravel.notifications.NotificationsStatus
import io.rebble.libpebblecommon.connection.ConnectedPebbleDevice
import io.rebble.libpebblecommon.connection.ConnectingPebbleDevice
import io.rebble.libpebblecommon.connection.PebbleDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(
    private val connection: GravelConnection,
    private val notifications: NotificationsStatus,
    private val calendar: CalendarAccess,
) : ViewModel() {

    private val notificationsGranted = MutableStateFlow(notifications.isAccessGranted)
    private val calendarGranted = MutableStateFlow(calendar.isGranted)

    val state: StateFlow<HomeState> =
        combine(connection.watches, notificationsGranted, calendarGranted) { watches, notif, cal ->
            HomeState(watch = watches.toStatus(), notificationsGranted = notif, calendarGranted = cal)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    /** Grants are changed outside the app (Settings / system dialog); re-read on every resume. */
    fun refreshGrants() {
        notificationsGranted.value = notifications.isAccessGranted
        calendarGranted.value = calendar.isGranted
    }

    val calendarPermissions: List<String> get() = calendar.permissions

    fun onCalendarPermissionResult() {
        val granted = calendar.isGranted
        calendarGranted.value = granted
        if (granted) calendar.onGranted()
    }

    fun rescan() = connection.startScan()

    fun requestNotificationAccess() = notifications.requestAccess()

    fun sendTestNotification() = notifications.sendTestNotification()
}

internal fun List<PebbleDevice>.toStatus(): WatchStatus {
    val connected = filterIsInstance<ConnectedPebbleDevice>()
    return when {
        connected.isNotEmpty() -> WatchStatus.Connected(connected.map { it.displayName() })
        any { it is ConnectingPebbleDevice } -> WatchStatus.Connecting
        isNotEmpty() -> WatchStatus.Found(size)
        else -> WatchStatus.Searching
    }
}

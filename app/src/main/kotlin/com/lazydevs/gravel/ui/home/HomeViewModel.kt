package com.lazydevs.gravel.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
) : ViewModel() {

    private val notificationsGranted = MutableStateFlow(notifications.isAccessGranted)

    val state: StateFlow<HomeState> =
        combine(connection.watches, notificationsGranted) { watches, granted ->
            HomeState(watch = watches.toStatus(), notificationsGranted = granted)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    /** Grants are changed outside the app (Settings / system dialog); re-read on every resume. */
    fun refreshGrants() {
        notificationsGranted.value = notifications.isAccessGranted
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

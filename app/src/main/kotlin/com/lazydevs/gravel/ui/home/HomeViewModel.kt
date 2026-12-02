package com.lazydevs.gravel.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.calendar.CalendarAccess
import com.lazydevs.gravel.core.GravelConnection
import com.lazydevs.gravel.notifications.NotificationsStatus
import com.lazydevs.gravel.voice.VoiceStatus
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
    private val voice: VoiceStatus,
) : ViewModel() {

    private val notificationsGranted = MutableStateFlow(notifications.isAccessGranted)
    private val calendarGranted = MutableStateFlow(calendar.isGranted)

    val state: StateFlow<HomeState> =
        combine(connection.watches, notificationsGranted, calendarGranted, voice.isActive) { watches, notif, cal, dictation ->
            HomeState(
                watch = watches.toStatus(),
                notificationsGranted = notif,
                calendarGranted = cal,
                dictationActive = dictation,
            )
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

    val voicePermission: String get() = voice.permission

    /** Start dictation if the mic permission is held; the UI asks for it first otherwise. */
    fun onVoicePermissionResult() {
        if (voice.isPermissionGranted) voice.start()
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

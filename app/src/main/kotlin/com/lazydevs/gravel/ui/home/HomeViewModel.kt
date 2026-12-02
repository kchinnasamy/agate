package com.lazydevs.gravel.ui.home

import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.calendar.CalendarAccess
import com.lazydevs.gravel.calls.CallAccess
import com.lazydevs.gravel.companion.CompanionLink
import com.lazydevs.gravel.core.GravelConnection
import com.lazydevs.gravel.notifications.NotificationsStatus
import com.lazydevs.gravel.voice.VoiceStatus
import io.rebble.libpebblecommon.connection.ConnectedPebbleDevice
import io.rebble.libpebblecommon.connection.ConnectingPebbleDevice
import io.rebble.libpebblecommon.connection.KnownPebbleDevice
import io.rebble.libpebblecommon.connection.PebbleDevice
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val connection: GravelConnection,
    private val notifications: NotificationsStatus,
    private val calendar: CalendarAccess,
    private val voice: VoiceStatus,
    private val companion: CompanionLink,
    private val calls: CallAccess,
) : ViewModel() {

    /** System consent dialogs the UI must launch (Companion Device Manager). */
    private val _linkRequests = MutableSharedFlow<IntentSender>(extraBufferCapacity = 1)
    val linkRequests: SharedFlow<IntentSender> = _linkRequests.asSharedFlow()

    private val notificationsGranted = MutableStateFlow(notifications.isAccessGranted)
    private val calendarGranted = MutableStateFlow(calendar.isGranted)
    private val callsGranted = MutableStateFlow(calls.isGranted)

    val state: StateFlow<HomeState> =
        combine(
            connection.watches, notificationsGranted, calendarGranted, voice.isActive, callsGranted,
        ) { watches, notif, cal, dictation, phone ->
            HomeState(
                watch = watches.toStatus(),
                notificationsGranted = notif,
                calendarGranted = cal,
                dictationActive = dictation,
                callsGranted = phone,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    /** Grants are changed outside the app (Settings / system dialog); re-read on every resume. */
    fun refreshGrants() {
        notificationsGranted.value = notifications.isAccessGranted
        calendarGranted.value = calendar.isGranted
        callsGranted.value = calls.isGranted
    }

    val callPermissions: List<String> get() = calls.permissions

    /**
     * After the call permissions: make sure the watch is a companion device too. That is what
     * lets Android bind libpebble3's in-call service, which gives answer/decline on the watch;
     * without it calls still show, via the phone-state broadcast.
     */
    fun onCallPermissionResult() {
        callsGranted.value = calls.isGranted
        if (!calls.isGranted || companion.isLinked) return
        viewModelScope.launch {
            companion.requestLink()?.let { _linkRequests.emit(it) }
        }
    }

    val calendarPermissions: List<String> get() = calendar.permissions

    fun onCalendarPermissionResult() {
        val granted = calendar.isGranted
        calendarGranted.value = granted
        if (granted) calendar.onGranted()
    }

    val voicePermission: String get() = voice.permission

    /**
     * After the mic permission: link the watch as a companion device first (one-time dialog), which
     * is what lets dictation come back by itself after reboots and updates; then start it.
     */
    fun onVoicePermissionResult() {
        if (!voice.isPermissionGranted) return
        viewModelScope.launch {
            val sender = if (companion.isLinked) null else companion.requestLink()
            if (sender != null) {
                startVoiceAfterLink = true
                _linkRequests.emit(sender)
            } else {
                connection.reconnectDropped() // requestLink() may have disconnected before failing
                voice.start()
            }
        }
    }

    private var startVoiceAfterLink = false

    /** The companion dialog closed (approved or not): reconnect the watch and finish what started it. */
    fun onCompanionLinkResult() {
        viewModelScope.launch {
            connection.reconnectDropped()
            companion.observePresence()
            if (startVoiceAfterLink) {
                startVoiceAfterLink = false
                voice.start()
            }
        }
    }


    fun requestNotificationAccess() = notifications.requestAccess()

    fun sendTestNotification() = notifications.sendTestNotification()
}

internal fun List<PebbleDevice>.toStatus(): WatchStatus {
    val known = filterIsInstance<KnownPebbleDevice>()
    val connected = known.filterIsInstance<ConnectedPebbleDevice>()
    return when {
        connected.isNotEmpty() -> WatchStatus.Connected(connected.map { it.displayName() })
        known.any { it is ConnectingPebbleDevice } -> WatchStatus.Connecting
        known.isNotEmpty() -> WatchStatus.Found(known.size)
        else -> WatchStatus.None
    }
}

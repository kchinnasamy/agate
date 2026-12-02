package com.lazydevs.gravel.ui.home

import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.calendar.CalendarAccess
import com.lazydevs.gravel.calls.CallAccess
import com.lazydevs.gravel.companion.CompanionLink
import com.lazydevs.gravel.core.WatchSummary
import com.lazydevs.gravel.core.WatchLink
import com.lazydevs.gravel.core.WatchRepository
import com.lazydevs.gravel.notifications.NotificationsStatus
import com.lazydevs.gravel.voice.VoiceStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val watches: WatchRepository,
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
    private var startVoiceAfterLink = false

    val state: StateFlow<HomeState> = combine(
        watches.watches, notificationsGranted, calendarGranted, voice.isActive, callsGranted,
    ) { list, notif, cal, dictation, phone ->
        HomeState(
            watch = list.toStatus(),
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

    val calendarPermissions: List<String> get() = calendar.permissions
    val voicePermission: String get() = voice.permission
    val callPermissions: List<String> get() = calls.permissions

    fun onCalendarPermissionResult() {
        val granted = calendar.isGranted
        calendarGranted.value = granted
        if (granted) calendar.onGranted()
    }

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
                companion.onLinkDialogClosed()
                voice.start()
            }
        }
    }

    /**
     * After the call permissions: make sure the watch is a companion device too. That is what
     * lets Android bind libpebble3's in-call service, which gives answer/decline on the watch.
     */
    fun onCallPermissionResult() {
        callsGranted.value = calls.isGranted
        if (!calls.isGranted || companion.isLinked) return
        viewModelScope.launch {
            val sender = companion.requestLink()
            if (sender != null) _linkRequests.emit(sender) else companion.onLinkDialogClosed()
        }
    }

    /** The companion dialog closed (approved or not): reconnect the watch and finish what started it. */
    fun onCompanionLinkResult() {
        viewModelScope.launch {
            companion.onLinkDialogClosed()
            if (startVoiceAfterLink) {
                startVoiceAfterLink = false
                voice.start()
            }
        }
    }

    fun requestNotificationAccess() = notifications.requestAccess()
    fun sendTestNotification() = notifications.sendTestNotification()
}

internal fun List<WatchSummary>.toStatus(): WatchStatus {
    val paired = filter { it.paired }
    val connected = paired.filter { it.link == WatchLink.Connected }
    return when {
        connected.isNotEmpty() -> WatchStatus.Connected(connected.map { it.name }, connected.firstNotNullOfOrNull { it.battery })
        paired.any { it.link == WatchLink.Connecting } -> WatchStatus.Connecting
        paired.isNotEmpty() -> WatchStatus.Paired(paired.size)
        else -> WatchStatus.None
    }
}

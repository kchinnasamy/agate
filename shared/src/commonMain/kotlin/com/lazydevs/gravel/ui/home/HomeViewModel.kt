package com.lazydevs.gravel.ui.home

import com.lazydevs.gravel.companion.SystemDialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.calendar.CalendarAccess
import com.lazydevs.gravel.firmware.FirmwareRepository
import com.lazydevs.gravel.firmware.FirmwareState
import com.lazydevs.gravel.firmware.UpdateCheck
import kotlinx.coroutines.flow.flowOf
import com.lazydevs.gravel.weather.WeatherAccess
import com.lazydevs.gravel.weather.WeatherRepository
import com.lazydevs.gravel.calls.CallAccess
import com.lazydevs.gravel.companion.CompanionLink
import com.lazydevs.gravel.connection.BluetoothAccess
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
    private val weather: WeatherAccess,
    private val weatherRepository: WeatherRepository,
    private val bluetooth: BluetoothAccess,
    private val firmware: FirmwareRepository? = null,
) : ViewModel() {

    /** System consent dialogs the UI must launch (Companion Device Manager). */
    private val _linkRequests = MutableSharedFlow<SystemDialog>(extraBufferCapacity = 1)
    val linkRequests: SharedFlow<SystemDialog> = _linkRequests.asSharedFlow()

    private val notificationsGranted = MutableStateFlow(notifications.isAccessGranted)
    private val calendarGranted = MutableStateFlow(calendar.isGranted)
    private val weatherGranted = MutableStateFlow(weather.isGranted)
    private val weatherBackgroundGranted = MutableStateFlow(weather.isBackgroundGranted)
    private val callsGranted = MutableStateFlow(calls.isGranted)
    private val bluetoothGranted = MutableStateFlow(bluetooth.isGranted)
    private val companionLinked = MutableStateFlow(companion.isLinked)
    private var startVoiceAfterLink = false

    private val base = combine(
        watches.watches, notificationsGranted, calendarGranted, voice.isActive, callsGranted,
    ) { list, notif, cal, dictation, phone ->
        HomeState(
            watch = list.toStatus(),
            pairedCount = list.count { it.paired },
            notificationsGranted = notif,
            canSendTestNotification = notifications.canSendTest,
            calendarGranted = cal,
            dictationActive = dictation,
            dictationSupported = voice.isSupported,
            callsGranted = phone,
        )
    }

    private val extras = combine(watches.otherCompanionApps, firmware?.state ?: flowOf(FirmwareState()), companionLinked) { others, fw, linked ->
        Triple(others, (fw.update as? UpdateCheck.Available)?.version, linked)
    }

    private val main = combine(base, weatherGranted, weatherBackgroundGranted, bluetoothGranted, weatherRepository.state) { home, wx, wxBg, bt, weather ->
        home.copy(
            // libpebble3 keeps trying without the grant; the hero should not promise a connection.
            watch = if (!bt && home.watch is WatchStatus.Connecting) WatchStatus.Paired(home.pairedCount) else home.watch,
            weatherGranted = wx,
            weatherBackgroundGranted = wxBg,
            bluetoothGranted = bt,
            weatherSummary = weather.currentTemp?.let { t ->
                listOfNotNull("$t°${if (weather.fahrenheit) "F" else "C"}", weather.locationName).joinToString(" · ")
            },
        )
    }

    val state: StateFlow<HomeState> = combine(main, extras) { home, (others, fw, linked) ->
        home.copy(otherCompanions = others, firmwareAvailable = fw, companionLinked = linked)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    /** Grants are changed outside the app (Settings / system dialog); re-read on every resume. */
    fun refreshGrants() {
        notificationsGranted.value = notifications.isAccessGranted
        calendarGranted.value = calendar.isGranted
        // Granted from system Settings rather than our dialog: libpebble3 still has to be told.
        val hadCalls = callsGranted.value
        callsGranted.value = calls.isGranted
        if (!hadCalls && calls.isGranted) calls.onGranted()
        weatherGranted.value = weather.isGranted
        weatherBackgroundGranted.value = weather.isBackgroundGranted
        val hadBluetooth = bluetoothGranted.value
        bluetoothGranted.value = bluetooth.isGranted
        if (!hadBluetooth && bluetooth.isGranted) bluetooth.onGranted()
        companionLinked.value = companion.isLinked
    }

    /** Ask Android to make Gravel the watch's companion again (a one-time system dialog). */
    fun linkCompanion() {
        if (companion.isLinked) { companionLinked.value = true; return }
        viewModelScope.launch {
            val sender = companion.requestLink()
            if (sender != null) _linkRequests.emit(sender) else companion.onLinkDialogClosed()
        }
    }

    val bluetoothPermissions: List<String> get() = bluetooth.permissions

    fun onBluetoothPermissionResult() {
        val granted = bluetooth.isGranted
        bluetoothGranted.value = granted
        if (granted) bluetooth.onGranted()
    }

    val calendarPermissions: List<String> get() = calendar.permissions
    val weatherPermissions: List<String> get() = weather.permissions
    val backgroundLocationPermission: String? get() = weather.backgroundPermission

    fun onBackgroundLocationResult() {
        val granted = weather.isBackgroundGranted
        weatherBackgroundGranted.value = granted
        if (granted) viewModelScope.launch { weatherRepository.refresh() }
    }

    fun onWeatherPermissionResult() {
        val granted = weather.isGranted
        weatherGranted.value = granted
        if (granted) viewModelScope.launch { weatherRepository.refresh() }
    }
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
        if (!calls.isGranted) return
        calls.onGranted()
        if (companion.isLinked) return
        viewModelScope.launch {
            val sender = companion.requestLink()
            if (sender != null) _linkRequests.emit(sender) else companion.onLinkDialogClosed()
        }
    }

    /** The companion dialog closed (approved or not): reconnect the watch and finish what started it. */
    fun onCompanionLinkResult() {
        companionLinked.value = companion.isLinked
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

fun List<WatchSummary>.toStatus(): WatchStatus {
    val paired = filter { it.paired }
    val connected = paired.filter { it.link == WatchLink.Connected }
    return when {
        connected.isNotEmpty() -> WatchStatus.Connected(connected.map { it.name }, connected.firstNotNullOfOrNull { it.battery })
        paired.any { it.link == WatchLink.Connecting } -> WatchStatus.Connecting
        paired.isNotEmpty() -> WatchStatus.Paired(paired.size, pairingLost = paired.any { it.pairingLost })
        else -> WatchStatus.None
    }
}

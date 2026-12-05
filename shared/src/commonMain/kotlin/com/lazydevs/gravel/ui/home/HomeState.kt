package com.lazydevs.gravel.ui.home

/** Everything the home screen renders. Pure data: no Android types, trivially previewable. */
data class HomeState(
    val watch: WatchStatus = WatchStatus.None,
    val pairedCount: Int = 0,
    val notificationsGranted: Boolean = false,
    val canSendTestNotification: Boolean = true,
    val calendarGranted: Boolean = false,
    val dictationActive: Boolean = false,
    val dictationSupported: Boolean = true,
    val callsGranted: Boolean = false,
    /** Gravel is the watch's companion app in Android's eyes; app calls and dictation restore need it. */
    val companionLinked: Boolean = true,
    val weatherGranted: Boolean = false,
    /** Location "all the time"; false shows the second grant step under the weather row. */
    val weatherBackgroundGranted: Boolean = true,
    /** Nearby-devices permission; without it the connection service cannot run. */
    val bluetoothGranted: Boolean = true,
    /** e.g. "21°C · Berkeley" once a forecast has been pushed. */
    val weatherSummary: String? = null,
    /** Other installed apps that would compete for the watch connection. */
    val otherCompanions: List<String> = emptyList(),
    /** A newer PebbleOS the Firmware screen can install, e.g. "v4.47.3". */
    val firmwareAvailable: String? = null,
)

sealed interface WatchStatus {
    /** No watch has been paired with Gravel yet. */
    data object None : WatchStatus
    data class Paired(val count: Int, val pairingLost: Boolean = false) : WatchStatus
    data object Connecting : WatchStatus
    data class Connected(val names: List<String>, val battery: Int? = null) : WatchStatus
}

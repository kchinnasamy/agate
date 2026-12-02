package com.lazydevs.gravel.ui.home

/** Everything the home screen renders. Pure data: no Android types, trivially previewable. */
data class HomeState(
    val watch: WatchStatus = WatchStatus.Searching,
    val notificationsGranted: Boolean = false,
    val calendarGranted: Boolean = false,
    val dictationActive: Boolean = false,
    val callsGranted: Boolean = false,
)

sealed interface WatchStatus {
    data object Searching : WatchStatus
    data class Found(val count: Int) : WatchStatus
    data object Connecting : WatchStatus
    data class Connected(val names: List<String>) : WatchStatus
}

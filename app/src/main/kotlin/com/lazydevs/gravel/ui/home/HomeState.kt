package com.lazydevs.gravel.ui.home

/** Everything the home screen renders. Pure data: no Android types, trivially previewable. */
data class HomeState(
    val watch: WatchStatus = WatchStatus.None,
    val notificationsGranted: Boolean = false,
    val calendarGranted: Boolean = false,
    val dictationActive: Boolean = false,
    val callsGranted: Boolean = false,
)

sealed interface WatchStatus {
    /** No watch has been paired with Gravel yet. */
    data object None : WatchStatus
    data object Searching : WatchStatus
    data class Found(val count: Int) : WatchStatus
    data object Connecting : WatchStatus
    data class Connected(val names: List<String>) : WatchStatus
}

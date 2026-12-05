package com.lazydevs.gravel.ui.watches

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.core.WatchRepository
import kotlinx.coroutines.flow.SharingStarted
import com.lazydevs.gravel.core.Screenshot
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import com.lazydevs.gravel.companion.SystemDialog
import com.lazydevs.gravel.companion.CompanionLink
import com.lazydevs.gravel.core.WatchLink
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Paired watches and nearby ones. Pairing is always a user choice here; libpebble3 handles
 * reconnecting paired watches on its own (and remembers a deliberate disconnect).
 */
class WatchesViewModel(
    private val watches: WatchRepository,
    /** Where a screenshot went ("" when the platform shows its own UI), null when saving failed; injected for tests. */
    private val saveScreenshot: (Screenshot) -> String? = { null },
    private val companion: CompanionLink? = null,
) : ViewModel() {
    private val _messages = MutableSharedFlow<WatchesMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<WatchesMessage> = _messages.asSharedFlow()

    /** Companion-device consent dialogs the UI must launch. */
    private val _linkRequests = MutableSharedFlow<SystemDialog>(extraBufferCapacity = 1)
    val linkRequests: SharedFlow<SystemDialog> = _linkRequests.asSharedFlow()

    /**
     * Pair a nearby watch, then make Gravel its companion app as soon as it has connected, the way
     * microPebble does during pairing. The link is what lets Android hand app calls to the watch
     * and restart dictation after a reboot.
     */
    fun pair(id: String) {
        watches.connect(id)
        val link = companion ?: return
        if (link.isLinked) return
        viewModelScope.launch {
            val connected = withTimeoutOrNull(2.minutes) {
                watches.watches.first { list -> list.any { it.id == id && it.link == WatchLink.Connected } }
            }
            if (connected == null) return@launch
            val sender = link.requestLink(id)
            if (sender != null) _linkRequests.emit(sender) else link.onLinkDialogClosed()
        }
    }

    fun onLinkDialogClosed() {
        viewModelScope.launch { companion?.onLinkDialogClosed() }
    }


    val state: StateFlow<WatchesState> = combine(watches.watches, watches.isScanning, watches.bluetoothOn) { list, scanning, bt ->
        WatchesState(
            bluetoothOn = bt,
            scanning = scanning,
            known = list.filter { it.paired },
            nearby = list.filter { !it.paired },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WatchesState())

    fun toggleScan() = if (watches.isScanning.value) watches.stopScan() else watches.startScan()
    fun connect(id: String) = watches.connect(id)
    fun disconnect(id: String) = watches.disconnect(id)
    fun forget(id: String) = watches.forget(id)
    fun rename(id: String, nickname: String?) = watches.rename(id, nickname)

    fun screenshot(id: String) {
        viewModelScope.launch {
            val shot = watches.screenshot(id)
            val path = shot?.let(saveScreenshot)
            if (path?.isEmpty() == true) return@launch // The platform's own UI took over.
            _messages.emit(if (path != null) WatchesMessage.ScreenshotSaved(path) else WatchesMessage.ScreenshotFailed)
        }
    }
}

sealed interface WatchesMessage {
    data class ScreenshotSaved(val path: String) : WatchesMessage
    data object ScreenshotFailed : WatchesMessage
}

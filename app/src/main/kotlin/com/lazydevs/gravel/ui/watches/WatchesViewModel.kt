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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Paired watches and nearby ones. Pairing is always a user choice here; libpebble3 handles
 * reconnecting paired watches on its own (and remembers a deliberate disconnect).
 */
class WatchesViewModel(
    private val watches: WatchRepository,
    /** Where a screenshot went, or null when saving failed; injected so the view model stays testable. */
    private val saveScreenshot: (Screenshot) -> String? = { null },
) : ViewModel() {
    private val _messages = MutableSharedFlow<WatchesMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<WatchesMessage> = _messages.asSharedFlow()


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
            _messages.emit(if (path != null) WatchesMessage.ScreenshotSaved(path) else WatchesMessage.ScreenshotFailed)
        }
    }
}

sealed interface WatchesMessage {
    data class ScreenshotSaved(val path: String) : WatchesMessage
    data object ScreenshotFailed : WatchesMessage
}

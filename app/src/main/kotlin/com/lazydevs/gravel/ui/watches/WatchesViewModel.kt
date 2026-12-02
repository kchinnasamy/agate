package com.lazydevs.gravel.ui.watches

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.core.WatchRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Paired watches and nearby ones. Pairing is always a user choice here; libpebble3 handles
 * reconnecting paired watches on its own (and remembers a deliberate disconnect).
 */
class WatchesViewModel(private val watches: WatchRepository) : ViewModel() {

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
}

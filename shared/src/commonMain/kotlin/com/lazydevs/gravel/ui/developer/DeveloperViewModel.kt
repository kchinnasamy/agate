package com.lazydevs.gravel.ui.developer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.developer.DeveloperRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DeveloperViewModel(
    private val developer: DeveloperRepository,
    /** Produces the log bundle and hands it to the system share sheet; host-provided. */
    private val exportLogs: suspend () -> Unit,
) : ViewModel() {

    private val exporting = MutableStateFlow(false)

    val state: StateFlow<DeveloperState> = combine(
        developer.watchConnected, developer.active, developer.error, developer.phoneAddress, exporting,
    ) { connected, active, error, address, exp ->
        DeveloperState(
            devConnectionSupported = developer.isSupported,
            watchConnected = connected,
            devConnectionActive = active,
            devConnectionError = error,
            endpoint = address?.let { "$it:$DEV_CONNECTION_PORT" },
            exporting = exp,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DeveloperState())

    fun setDevConnection(enabled: Boolean) {
        viewModelScope.launch { if (enabled) developer.start() else developer.stop() }
    }

    fun exportLogs() {
        viewModelScope.launch {
            exporting.value = true
            try { exportLogs.invoke() } finally { exporting.value = false }
        }
    }

    companion object {
        /** libpebble3's LAN developer connection port (DevConnectionLANServer.PORT). */
        const val DEV_CONNECTION_PORT = 9000
    }
}

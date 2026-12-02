package com.lazydevs.gravel.ui.watches

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.core.GravelConnection
import io.rebble.libpebblecommon.connection.ActiveDevice
import io.rebble.libpebblecommon.connection.ConnectedPebbleDevice
import io.rebble.libpebblecommon.connection.ConnectingPebbleDevice
import io.rebble.libpebblecommon.connection.KnownPebbleDevice
import io.rebble.libpebblecommon.connection.PebbleDevice
import io.rebble.libpebblecommon.connection.bt.BluetoothState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Paired watches and nearby ones. Pairing is always a user choice here; libpebble3 handles
 * reconnecting paired watches on its own (and remembers a deliberate disconnect).
 */
class WatchesViewModel(private val connection: GravelConnection) : ViewModel() {

    val state: StateFlow<WatchesState> = combine(
        connection.watches, connection.isScanning, connection.bluetoothEnabled,
    ) { devices, scanning, bt ->
        WatchesState(
            bluetoothOn = bt == BluetoothState.Enabled,
            scanning = scanning,
            known = devices.filterIsInstance<KnownPebbleDevice>().map { it.toRow() },
            nearby = devices.filter { it !is KnownPebbleDevice }.map {
                NearbyWatchRow(it.identifier.asString, it.displayName(), pairing = it is ConnectingPebbleDevice)
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WatchesState())

    fun toggleScan() = if (connection.isScanning.value) connection.stopScan() else connection.startScan()

    fun connect(id: String) = withDevice(id) { it.connect() }

    fun disconnect(id: String) = withDevice(id) { (it as? ActiveDevice)?.disconnect() }

    fun forget(id: String) = withDevice(id) { (it as? KnownPebbleDevice)?.forget() }

    private fun withDevice(id: String, block: (PebbleDevice) -> Unit) {
        viewModelScope.launch {
            connection.watches.first().firstOrNull { it.identifier.asString == id }?.let(block)
        }
    }
}

private fun KnownPebbleDevice.toRow() = KnownWatchRow(
    id = identifier.asString,
    name = displayName(),
    link = when (this) {
        is ConnectedPebbleDevice -> WatchLink.Connected
        is ConnectingPebbleDevice -> WatchLink.Connecting
        else -> WatchLink.Disconnected
    },
    firmware = runningFwVersion,
    failure = connectionFailureInfo?.let { "${it.reason} (${it.times}x)" },
)

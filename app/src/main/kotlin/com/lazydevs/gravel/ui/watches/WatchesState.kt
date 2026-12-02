package com.lazydevs.gravel.ui.watches

data class WatchesState(
    val bluetoothOn: Boolean = true,
    val scanning: Boolean = false,
    val known: List<KnownWatchRow> = emptyList(),
    val nearby: List<NearbyWatchRow> = emptyList(),
)

enum class WatchLink { Connected, Connecting, Disconnected }

data class KnownWatchRow(
    val id: String,
    val name: String,
    val link: WatchLink,
    val firmware: String,
    val failure: String?,
)

data class NearbyWatchRow(val id: String, val name: String, val pairing: Boolean)

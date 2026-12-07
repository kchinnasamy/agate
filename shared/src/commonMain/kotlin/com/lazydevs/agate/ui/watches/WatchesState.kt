package com.lazydevs.agate.ui.watches

import com.lazydevs.agate.core.WatchSummary

data class WatchesState(
    val bluetoothOn: Boolean = true,
    val scanning: Boolean = false,
    val known: List<WatchSummary> = emptyList(),
    val nearby: List<WatchSummary> = emptyList(),
)

package com.lazydevs.gravel.ui.watches

import com.lazydevs.gravel.core.WatchSummary

data class WatchesState(
    val bluetoothOn: Boolean = true,
    val scanning: Boolean = false,
    val known: List<WatchSummary> = emptyList(),
    val nearby: List<WatchSummary> = emptyList(),
)

package com.lazydevs.gravel.ui.developer

data class DeveloperState(
    val devConnectionSupported: Boolean = true,
    val watchConnected: Boolean = false,
    val devConnectionActive: Boolean = false,
    val devConnectionError: String? = null,
    /** e.g. "192.168.1.20:9000", null when not on Wi-Fi. */
    val endpoint: String? = null,
    val exporting: Boolean = false,
)

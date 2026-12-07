package com.lazydevs.agate.ui.config

sealed interface ConfigState {
    data object Loading : ConfigState
    data class Page(val url: String) : ConfigState
    data class Unavailable(val reason: String) : ConfigState
    data object Done : ConfigState
}

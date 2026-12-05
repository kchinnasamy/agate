package com.lazydevs.gravel.developer

import kotlinx.coroutines.flow.Flow

/** The developer connection (pebble tool over Wi-Fi), free of library types. */
interface DeveloperRepository {
    /** False where the connection is not built (iOS); the switch is hidden. */
    val isSupported: Boolean get() = true
    /** True while a watch is connected, i.e. the developer connection can be started. */
    val watchConnected: Flow<Boolean>
    val active: Flow<Boolean>
    val error: Flow<String?>
    /** This phone's Wi-Fi address, or null when not on Wi-Fi. */
    val phoneAddress: Flow<String?>

    suspend fun start()
    suspend fun stop()
}

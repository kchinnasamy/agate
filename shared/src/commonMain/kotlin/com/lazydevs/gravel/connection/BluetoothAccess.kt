package com.lazydevs.gravel.connection

/** The runtime grant the watch connection cannot run without. */
interface BluetoothAccess {
    val permissions: List<String>
    val isGranted: Boolean

    /** Start whatever was waiting for the grant (the connection service). */
    fun onGranted()
}

package com.lazydevs.agate.companion

import android.companion.AssociationInfo
import android.companion.CompanionDeviceService
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.lazydevs.agate.connection.AgateConnectionService

/**
 * Bound by Android while the linked watch is nearby (device presence). While bound, Android treats
 * the app much like a foreground one, which is what lets the microphone service come back after
 * the phone has been idle. The callbacks also give us a nudge to bring the connection back.
 */
@RequiresApi(Build.VERSION_CODES.S)
class AgateCompanionService : CompanionDeviceService() {

    // Android 13+ calls this one; 12 calls the address variant below.
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    @Deprecated("Deprecated in Java")
    override fun onDeviceAppeared(associationInfo: AssociationInfo) {
        Log.d(TAG, "watch appeared: ${associationInfo.displayName}")
        restore()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    @Deprecated("Deprecated in Java")
    override fun onDeviceDisappeared(associationInfo: AssociationInfo) {
        Log.d(TAG, "watch disappeared: ${associationInfo.displayName}")
    }

    @Deprecated("Deprecated in Java")
    override fun onDeviceAppeared(address: String) {
        Log.d(TAG, "watch appeared: $address")
        restore()
    }

    @Deprecated("Deprecated in Java")
    override fun onDeviceDisappeared(address: String) {
        Log.d(TAG, "watch disappeared: $address")
    }

    /**
     * Android's presence comes from the watch's Bluetooth advertisements, and a connected watch
     * barely advertises, so "appeared" and "disappeared" alternate every few seconds while the
     * watch stays connected. Restarting a service that is already running would wake the phone
     * for nothing each time; only a stopped one needs bringing back.
     */
    private fun restore() {
        if (AgateConnectionService.running) return
        Log.i(TAG, "connection service was stopped; starting it")
        AgateConnectionService.start(this)
    }

    private companion object {
        const val TAG = "AgateCompanion"
    }
}

package com.lazydevs.gravel.companion

import android.companion.AssociationInfo
import android.companion.CompanionDeviceService
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.lazydevs.gravel.connection.GravelConnectionService

/**
 * Bound by Android while the linked watch is nearby (device presence). While bound, Android treats
 * the app much like a foreground one, which is what lets the microphone service come back after
 * the phone has been idle. The callbacks also give us a nudge to bring the connection back.
 */
@RequiresApi(Build.VERSION_CODES.S)
class GravelCompanionService : CompanionDeviceService() {

    // Android 13+ calls this one; 12 calls the address variant below.
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    @Deprecated("Deprecated in Java")
    override fun onDeviceAppeared(associationInfo: AssociationInfo) {
        Log.i(TAG, "watch appeared: ${associationInfo.displayName}")
        restore()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    @Deprecated("Deprecated in Java")
    override fun onDeviceDisappeared(associationInfo: AssociationInfo) {
        Log.i(TAG, "watch disappeared: ${associationInfo.displayName}")
    }

    @Deprecated("Deprecated in Java")
    override fun onDeviceAppeared(address: String) {
        Log.i(TAG, "watch appeared: $address")
        restore()
    }

    @Deprecated("Deprecated in Java")
    override fun onDeviceDisappeared(address: String) {
        Log.i(TAG, "watch disappeared: $address")
    }

    private fun restore() {
        GravelConnectionService.start(this)
    }

    private companion object {
        const val TAG = "GravelCompanion"
    }
}

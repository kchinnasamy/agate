package com.lazydevs.gravel.connection

import android.Manifest
import android.content.Context
import android.os.Build

class AndroidBluetoothAccess(private val context: Context) : BluetoothAccess {
    override val permissions: List<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    override val isGranted: Boolean get() = GravelConnectionService.hasBluetoothPermission(context)

    override fun onGranted() = GravelConnectionService.start(context)
}

package com.lazydevs.gravel.calls

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import io.rebble.libpebblecommon.connection.LibPebble

class AndroidCallAccess(private val context: Context, private val libPebble: LibPebble) : CallAccess {
    // READ_PHONE_STATE: ringing/off-hook state. READ_CALL_LOG: the incoming number on Android 9+.
    // READ_CONTACTS: caller name on the watch instead of a bare number.
    override val permissions: List<String> = listOf(
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.READ_CONTACTS,
    )

    override val isGranted: Boolean
        get() = permissions.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    override fun onGranted() = libPebble.doStuffAfterPermissionsGranted()
}

package com.lazydevs.gravel.calendar

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import io.rebble.libpebblecommon.connection.LibPebble

class AndroidCalendarAccess(
    private val context: Context,
    private val libPebble: LibPebble,
) : CalendarAccess {

    override val permissions: List<String> =
        listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)

    override val isGranted: Boolean
        get() = permissions.all {
            context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
        }

    override fun onGranted() = libPebble.doStuffAfterPermissionsGranted()
}

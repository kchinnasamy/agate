package com.lazydevs.gravel.weather

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/** Location permission, which is all the watch's weather needs from the phone. */
interface WeatherAccess {
    /** Runtime permissions the UI must request. Either one being granted is enough. */
    val permissions: List<String>
    val isGranted: Boolean

    /**
     * "Allow all the time". Without it Android hands a backgrounded app no location at all, so
     * watchfaces asking through PebbleKit JS and the hourly weather refresh only work while a
     * Gravel screen is open. Null where the OS has no such grant.
     */
    val backgroundPermission: String?
    val isBackgroundGranted: Boolean
}

class AndroidWeatherAccess(private val context: Context) : WeatherAccess {
    override val permissions = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
    override val isGranted: Boolean
        get() = permissions.any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    override val backgroundPermission: String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Manifest.permission.ACCESS_BACKGROUND_LOCATION else null

    override val isBackgroundGranted: Boolean
        get() = backgroundPermission?.let { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED } ?: true
}

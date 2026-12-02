package com.lazydevs.gravel.weather

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager

/** Location permission, which is all the watch's weather needs from the phone. */
interface WeatherAccess {
    /** Runtime permissions the UI must request. Either one being granted is enough. */
    val permissions: List<String>
    val isGranted: Boolean
}

class AndroidWeatherAccess(private val context: Context) : WeatherAccess {
    override val permissions = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
    override val isGranted: Boolean
        get() = permissions.any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
}

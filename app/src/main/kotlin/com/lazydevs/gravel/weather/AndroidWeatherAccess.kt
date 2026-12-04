package com.lazydevs.gravel.weather

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

class AndroidWeatherAccess(private val context: Context) : WeatherAccess {
    override val permissions = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
    override val isGranted: Boolean
        get() = permissions.any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    override val backgroundPermission: String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Manifest.permission.ACCESS_BACKGROUND_LOCATION else null

    override val isBackgroundGranted: Boolean
        get() = backgroundPermission?.let { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED } ?: true
}

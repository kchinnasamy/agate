package com.lazydevs.gravel.weather

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds

/** LocationManager fixes and the system geocoder. */
class AndroidLocationSource(private val context: Context) : LocationSource {

    override fun networkLocationOff(): Boolean = context.getSystemService(LocationManager::class.java)
        ?.let { lm -> runCatching { !lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) } ?: false

    @SuppressLint("MissingPermission") // checked via WeatherAccess before we get here
    override suspend fun current(): GeoPoint? = withContext(Dispatchers.IO) {
        val lm = context.getSystemService(LocationManager::class.java) ?: return@withContext null
        val providers = listOf("fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                for (provider in providers) {
                    val fix = withTimeoutOrNull(20.seconds) {
                        suspendCancellableCoroutine { cont ->
                            val signal = CancellationSignal()
                            cont.invokeOnCancellation { signal.cancel() }
                            lm.getCurrentLocation(provider, signal, context.mainExecutor) { cont.resume(it) }
                        }
                    }
                    if (fix != null) return@withContext GeoPoint(fix.latitude, fix.longitude)
                }
            }
            providers.mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }?.let { GeoPoint(it.latitude, it.longitude) }
        } catch (e: SecurityException) {
            Log.w(TAG, "location denied: $e"); null
        }
    }

    @Suppress("DEPRECATION") // the async overload is API 33+; this one still works on all supported versions
    override suspend fun placeName(latitude: Double, longitude: Double): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        runCatching {
            Geocoder(context).getFromLocation(latitude, longitude, 1)?.firstOrNull()
                ?.let { it.locality ?: it.subLocality ?: it.subAdminArea ?: it.adminArea ?: it.countryName }
        }.onFailure { Log.w(TAG, "geocoder failed: $it") }.getOrNull()
    }

    private companion object { const val TAG = "GravelWeather" }
}

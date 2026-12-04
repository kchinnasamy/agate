package com.lazydevs.gravel.weather

data class GeoPoint(val latitude: Double, val longitude: Double)

/** The phone's position, from whatever the platform offers. */
interface LocationSource {
    /** A fresh fix, else the last known one; null when there is none or access is denied. */
    suspend fun current(): GeoPoint?

    /** True when coarse network location is switched off, which makes fixes slow or impossible. */
    fun networkLocationOff(): Boolean = false

    /** A town name from the platform's own geocoder, or null to fall back to Nominatim. */
    suspend fun placeName(latitude: Double, longitude: Double): String? = null
}

/** Regions that use Fahrenheit, by ISO country code. */
val FAHRENHEIT_REGIONS = setOf("US", "LR", "MM", "BS", "BZ", "KY", "PW")

package com.lazydevs.gravel.weather

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow

data class WeatherState(
    /** The user wants weather sent (default on once location is granted). */
    val enabled: Boolean = true,
    val locationName: String? = null,
    val currentTemp: Int? = null,
    val fahrenheit: Boolean = false,
    val description: String? = null,
    /** Epoch millis of the last successful push to the watch. */
    val lastUpdated: Long? = null,
    val refreshing: Boolean = false,
    val error: WeatherError? = null,
    /** The phone's network location provider is off; fixes may fail indoors. */
    val networkLocationOff: Boolean = false,
)

enum class WeatherError { NoPermission, NoLocation, Network, Provider }

/** Keeps the watch's weather app fed; free of Android and library types. */
interface WeatherRepository {
    val state: Flow<WeatherState>
    fun setEnabled(enabled: Boolean)
    /** Fetch now and push to the watch. Returns false (with [WeatherState.error] set) on failure. */
    suspend fun refresh(): Boolean
    /** Refresh on connect and then hourly while enabled; call once from the long-lived service. */
    fun start(scope: CoroutineScope)
}

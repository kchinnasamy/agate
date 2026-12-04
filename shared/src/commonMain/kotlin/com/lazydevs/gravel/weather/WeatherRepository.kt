package com.lazydevs.gravel.weather

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

/** A saved place the watch's Weather app lists next to the current location. */
@Serializable
data class WeatherPlace(val id: String, val name: String, val latitude: Double, val longitude: Double)

/** Refresh intervals offered to the user, in minutes. */
val WEATHER_REFRESH_CHOICES = listOf(15, 30, 60, 180)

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
    /** Send the phone's own position as the watch's first location. */
    val useCurrentLocation: Boolean = true,
    val places: List<WeatherPlace> = emptyList(),
    val refreshMinutes: Int = 60,
    /** Answer watchfaces' dead OpenWeatherMap calls from Open-Meteo. */
    val answerBrokenApps: Boolean = true,
)

enum class WeatherError { NoPermission, NoLocation, Network, Provider }

/** Keeps the watch's weather app fed; free of Android and library types. */
interface WeatherRepository {
    val state: Flow<WeatherState>
    fun setEnabled(enabled: Boolean)
    /** Fetch now and push to the watch. Returns false (with [WeatherState.error] set) on failure. */
    suspend fun refresh(): Boolean
    /** Refresh on connect and then every [WeatherState.refreshMinutes] while enabled; call once from the long-lived service. */
    fun start(scope: CoroutineScope)

    fun setUseCurrentLocation(use: Boolean)
    fun addPlace(place: WeatherPlace)
    fun removePlace(id: String)
    fun setRefreshMinutes(minutes: Int)
    fun setAnswerBrokenApps(answer: Boolean)
    /** Places matching a free-text query, from the geocoder; empty on failure. */
    suspend fun searchPlaces(query: String): List<WeatherPlace>
}

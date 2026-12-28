package com.lazydevs.agate.weather

import com.lazydevs.agate.core.AgateConnection
import co.touchlab.kermit.Logger
import com.lazydevs.agate.net.Http
import com.lazydevs.agate.util.KeyValueStore
import com.lazydevs.agate.util.decimal
import kotlin.time.Clock
import io.rebble.libpebblecommon.connection.ConnectedPebbleDevice
import io.rebble.libpebblecommon.database.entity.EnumWatchPref
import io.rebble.libpebblecommon.database.entity.TemperatureUnits
import io.rebble.libpebblecommon.weather.WeatherDailyForecast
import io.rebble.libpebblecommon.weather.WeatherHourlyForecast
import io.rebble.libpebblecommon.weather.WeatherLocationData
import io.rebble.libpebblecommon.weather.WeatherType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.minutes
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.uuid.Uuid

/** Open-Meteo forecasts for the phone's position and saved places, pushed to the watch. */
class DefaultWeatherRepository(
    private val connection: AgateConnection,
    private val access: WeatherAccess,
    /** Where settings and the last summary are kept. */
    private val prefs: KeyValueStore,
    private val location: LocationSource,
    /** Fahrenheit when the watch says "Automatic"; follows the phone's region. */
    private val regionUsesFahrenheit: () -> Boolean,
    /** Pluggable for tests; default is a plain HTTP GET. */
    private val fetch: suspend (url: String) -> String = { Http.get(it) },
) : WeatherRepository {

    private val _state = MutableStateFlow(
        WeatherState(
            enabled = prefs.getBoolean(KEY_ENABLED, true),
            locationName = prefs.getString(KEY_LOCATION, null),
            currentTemp = prefs.getInt(KEY_TEMP, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE },
            fahrenheit = prefs.getBoolean(KEY_FAHRENHEIT, false),
            description = prefs.getString(KEY_DESCRIPTION, null),
            lastUpdated = prefs.getLong(KEY_UPDATED, 0L).takeIf { it > 0 },
            useCurrentLocation = prefs.getBoolean(KEY_USE_CURRENT, true),
            places = loadPlaces(),
            refreshMinutes = prefs.getInt(KEY_REFRESH_MIN, 60),
            answerBrokenApps = prefs.getBoolean(KEY_ANSWER_BROKEN, true),
        ),
    )

    override fun setAnswerBrokenApps(answer: Boolean) {
        prefs.putBoolean(KEY_ANSWER_BROKEN, answer)
        _state.update { it.copy(answerBrokenApps = answer) }
    }

    private fun loadPlaces(): List<WeatherPlace> =
        runCatching { Json.decodeFromString<List<WeatherPlace>>(prefs.getString(KEY_PLACES, null) ?: "[]") }.getOrDefault(emptyList())

    private fun savePlaces(places: List<WeatherPlace>) {
        prefs.putString(KEY_PLACES, Json.encodeToString(places))
        _state.update { it.copy(places = places) }
    }

    override fun setUseCurrentLocation(use: Boolean) {
        prefs.putBoolean(KEY_USE_CURRENT, use)
        _state.update { it.copy(useCurrentLocation = use) }
    }

    override fun addPlace(place: WeatherPlace) = savePlaces((_state.value.places.filterNot { it.id == place.id } + place).take(MAX_PLACES))

    override fun removePlace(id: String) = savePlaces(_state.value.places.filterNot { it.id == id })

    override fun setRefreshMinutes(minutes: Int) {
        prefs.putInt(KEY_REFRESH_MIN, minutes)
        _state.update { it.copy(refreshMinutes = minutes) }
    }

    override suspend fun searchPlaces(query: String): List<WeatherPlace> =
        runCatching { Nominatim.parseSearch(fetch(Nominatim.searchUrl(query))) }
            .onFailure { log.w("place search failed: $it") }
            .getOrDefault(emptyList())
    override val state: Flow<WeatherState> = _state
    private val refreshLock = Mutex()

    override fun setEnabled(enabled: Boolean) {
        prefs.putBoolean(KEY_ENABLED, enabled)
        _state.update { it.copy(enabled = enabled) }
    }

    override fun start(scope: CoroutineScope) {
        scope.launch {
            // On (re)connect: push what we have so the watch is never empty, then fetch fresh.
            connection.devices.map { d -> d.any { it is ConnectedPebbleDevice } }.distinctUntilChanged().collect { connected ->
                if (connected && _state.value.enabled) refresh()
            }
        }
        scope.launch {
            while (true) {
                delay(_state.value.refreshMinutes.minutes)
                if (_state.value.enabled) refresh()
            }
        }
    }

    override suspend fun refresh(): Boolean = refreshLock.withLock {
        val st = _state.value
        val wantCurrent = st.useCurrentLocation || st.places.isEmpty()
        if (wantCurrent && st.places.isEmpty() && !access.isGranted) return fail(WeatherError.NoPermission)
        val networkOff = location.networkLocationOff()
        _state.update { it.copy(refreshing = true, error = null, networkLocationOff = networkOff) }
        val fahrenheit = useFahrenheit()
        val now = Clock.System.now().toEpochMilliseconds()
        val pushed = mutableListOf<WeatherLocationData>()
        val forecasts = mutableListOf<Pair<String, Forecast>>()
        var firstError: WeatherError? = null

        // The phone's own position first: the watch shows it as "current location".
        if (wantCurrent && access.isGranted) {
            val here = location.current()
            if (here == null) {
                firstError = WeatherError.NoLocation
            } else {
                when (val r = fetchForecast(here.latitude, here.longitude, fahrenheit)) {
                    is FetchResult.Ok -> {
                        val name = placeName(here) ?: "Current location"
                        forecasts += name to r.forecast
                        pushed += r.forecast.toWatch(CURRENT_LOCATION_KEY, name, here.latitude, here.longitude, isCurrent = true, nowMillis = now)
                    }
                    is FetchResult.Failed -> firstError = r.error
                }
            }
        }
        for (place in st.places) {
            when (val r = fetchForecast(place.latitude, place.longitude, fahrenheit)) {
                is FetchResult.Ok -> {
                    forecasts += place.name to r.forecast
                    pushed += r.forecast.toWatch(Uuid.parse(place.id), place.name, place.latitude, place.longitude, isCurrent = false, nowMillis = now)
                }
                is FetchResult.Failed -> if (firstError == null) firstError = r.error
            }
        }
        if (pushed.isEmpty()) return fail(firstError ?: WeatherError.NoLocation)
        connection.lib.updateWeatherData(pushed)

        // The summary card shows the first location pushed: current location, else the first saved place.
        val (name, forecast) = forecasts.first()
        prefs.putString(KEY_LOCATION, name)
        prefs.putInt(KEY_TEMP, forecast.currentTemp)
        prefs.putBoolean(KEY_FAHRENHEIT, fahrenheit)
        prefs.putString(KEY_DESCRIPTION, WmoCode.describe(forecast.currentCode))
        prefs.putLong(KEY_UPDATED, now)
        _state.update {
            it.copy(
                refreshing = false, error = firstError, locationName = name, currentTemp = forecast.currentTemp,
                fahrenheit = fahrenheit, description = WmoCode.describe(forecast.currentCode), lastUpdated = now,
            )
        }
        log.i("weather pushed for ${pushed.size} location(s); summary: $name ${forecast.currentTemp}°")
        true
    }

    private sealed interface FetchResult {
        data class Ok(val forecast: Forecast) : FetchResult
        data class Failed(val error: WeatherError) : FetchResult
    }

    private suspend fun fetchForecast(latitude: Double, longitude: Double, fahrenheit: Boolean): FetchResult = try {
        FetchResult.Ok(OpenMeteo.parse(fetch(OpenMeteo.url(latitude, longitude, fahrenheit))))
    } catch (e: kotlinx.io.IOException) {
        log.w("weather fetch failed: $e"); FetchResult.Failed(WeatherError.Network)
    } catch (e: Exception) {
        log.w("weather parse failed: $e"); FetchResult.Failed(WeatherError.Provider)
    }

    private fun fail(error: WeatherError): Boolean {
        _state.update { it.copy(refreshing = false, error = error) }
        return false
    }

    /** The watch's own temperature preference wins; "Automatic" follows the phone's locale. */
    private suspend fun useFahrenheit(): Boolean {
        val pref = connection.lib.watchPrefs.first().firstOrNull { it.pref == EnumWatchPref.Temperature }?.value
        return when (pref) {
            TemperatureUnits.Celsius -> false
            TemperatureUnits.Fahrenheit -> true
            else -> regionUsesFahrenheit()
        }
    }

    /** System geocoder first; otherwise Nominatim, remembered per place so it is asked once. */
    private suspend fun placeName(here: GeoPoint): String? {
        val cacheKey = decimal(here.latitude, 2) + "," + decimal(here.longitude, 2)
        if (prefs.getString(KEY_PLACE_KEY, null) == cacheKey) prefs.getString(KEY_PLACE_NAME, null)?.let { return it }
        val name = location.placeName(here.latitude, here.longitude) ?: runCatching { Nominatim.parsePlace(fetch(Nominatim.url(here.latitude, here.longitude))) }
            .onFailure { log.w("reverse geocoding failed: $it") }.getOrNull()
        if (name != null) { prefs.putString(KEY_PLACE_KEY, cacheKey); prefs.putString(KEY_PLACE_NAME, name) }
        return name
    }

    companion object {
        private val log = Logger.withTag("AgateWeather")
        private const val KEY_PLACES = "places"
        private const val KEY_USE_CURRENT = "use_current"
        private const val KEY_REFRESH_MIN = "refresh_min"
        const val PREFS_NAME = "weather"
        const val KEY_ANSWER_BROKEN = "answer_broken_apps"
        private const val MAX_PLACES = 6
        private const val KEY_ENABLED = "enabled"
        private const val KEY_LOCATION = "location"
        private const val KEY_TEMP = "temp"
        private const val KEY_FAHRENHEIT = "fahrenheit"
        private const val KEY_DESCRIPTION = "description"
        private const val KEY_UPDATED = "updated"
        private const val KEY_PLACE_KEY = "place_key"
        private const val KEY_PLACE_NAME = "place_name"

        /** One stable key: Agate only tracks the phone's current location. */
        private val CURRENT_LOCATION_KEY = Uuid.parse("6f5a2e1c-0c8e-4d6b-9a3f-1d2e3c4b5a60")

        fun Forecast.toWatch(key: Uuid, name: String, latitude: Double, longitude: Double, isCurrent: Boolean, nowMillis: Long) = WeatherLocationData.WeatherLocationDataPopulated(
            key = key,
            currentTemp = currentTemp.toShort(),
            currentWeatherType = WmoCode.icon(currentCode).toWatch(),
            todayHighTemp = today.high.toShort(),
            todayLowTemp = today.low.toShort(),
            tomorrowWeatherType = WmoCode.icon(tomorrow.code).toWatch(),
            tomorrowHighTemp = tomorrow.high.toShort(),
            tomorrowLowTemp = tomorrow.low.toShort(),
            lastUpdateTimeUtcSecs = nowMillis / 1000,
            isCurrentLocation = isCurrent,
            locationName = name.take(32),
            forecastShort = WmoCode.describe(currentCode),
            todayFeelsLikeTemp = feelsLike?.toShort(),
            latitude = latitude,
            longitude = longitude,
            dailyForecast = days.map {
                WeatherDailyForecast(
                    highTemp = it.high.toShort(), lowTemp = it.low.toShort(),
                    weatherType = WmoCode.icon(it.code).toWatch(), precipProbability = it.precipProbability?.toShort(),
                    sunriseUtcSecs = it.sunrise, sunsetUtcSecs = it.sunset,
                )
            },
            todayPrecipProbability = today.precipProbability?.toShort(),
            todayWindSpeed = windSpeed,
            todayWindDirection = windDirection,
            locationUtcOffsetMin = utcOffsetSeconds / 60,
            // Open-Meteo's hours start at local midnight today, so 24 on is tomorrow.
            todayHourly = hourly.take(HOURS_PER_DAY).map { it.toWatch() },
            tomorrowHourly = hourly.drop(HOURS_PER_DAY).take(HOURS_PER_DAY).map { it.toWatch() },
        )

        private const val HOURS_PER_DAY = 24

        private fun ForecastHour.toWatch() = WeatherHourlyForecast(
            weatherType = WmoCode.icon(code).toWatch(),
            temp = temp.coerceIn(Byte.MIN_VALUE.toInt(), Byte.MAX_VALUE.toInt()).toByte(),
            precipProbability = precipProbability,
            precipMm = precipMm,
        )

        private fun WeatherIcon.toWatch(): WeatherType = when (this) {
            WeatherIcon.Sun -> WeatherType.Sun
            WeatherIcon.PartlyCloudy -> WeatherType.PartlyCloudy
            WeatherIcon.Cloudy -> WeatherType.CloudyDay
            WeatherIcon.LightRain -> WeatherType.LightRain
            WeatherIcon.HeavyRain -> WeatherType.HeavyRain
            WeatherIcon.LightSnow -> WeatherType.LightSnow
            WeatherIcon.HeavySnow -> WeatherType.HeavySnow
            WeatherIcon.RainAndSnow -> WeatherType.RainAndSnow
            WeatherIcon.Generic -> WeatherType.Generic
        }
    }
}

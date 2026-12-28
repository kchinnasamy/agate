package com.lazydevs.agate.weather

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import com.lazydevs.agate.util.decimal
import com.lazydevs.agate.util.languageTag
import com.lazydevs.agate.util.urlEncode
import kotlin.uuid.Uuid

/** One day of forecast, temperatures already in the requested unit; sun times in seconds UTC. */
data class ForecastDay(
    val code: Int,
    val high: Int,
    val low: Int,
    val precipProbability: Int?,
    val sunrise: Long? = null,
    val sunset: Long? = null,
)

/** One hour of forecast; [epoch] in seconds UTC, [precipMm] in millimetres. */
data class ForecastHour(val epoch: Long, val temp: Int, val code: Int, val precipProbability: Int? = null, val precipMm: Double? = null)

/** What Agate needs from a forecast, independent of the provider's JSON shape. */
data class Forecast(
    val currentTemp: Int,
    val feelsLike: Int?,
    val currentCode: Int,
    val windSpeed: Int?,
    val windDirection: Int?,
    val utcOffsetSeconds: Int,
    /** Today first, then following days. */
    val days: List<ForecastDay>,
    val sunriseEpoch: Long? = null,
    val sunsetEpoch: Long? = null,
    /** From local midnight on the first day: watchface hourly series and old faces' 3-hourly calls. */
    val hourly: List<ForecastHour> = emptyList(),
) {
    val today get() = days.first()
    val tomorrow get() = days.getOrElse(1) { days.first() }
}

/**
 * Open-Meteo (open-meteo.com): free, no API key, no account, which is why Agate uses it.
 * Everything here is pure so it can be unit-tested without Android.
 */
object OpenMeteo {
    const val ATTRIBUTION_URL = "https://open-meteo.com/"

    fun url(latitude: Double, longitude: Double, fahrenheit: Boolean, windMetresPerSecond: Boolean = false): String = buildString {
        append("https://api.open-meteo.com/v1/forecast")
        append("?latitude=").append(decimal(latitude, 4))
        append("&longitude=").append(decimal(longitude, 4))
        append("&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m,wind_direction_10m")
        append("&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset")
        append("&hourly=temperature_2m,weather_code,precipitation_probability,precipitation")
        append("&forecast_days=5&timezone=auto&timeformat=unixtime")
        append("&wind_speed_unit=").append(if (windMetresPerSecond) "ms" else "mph")
        if (fahrenheit) append("&temperature_unit=fahrenheit")
    }

    fun parse(json: String): Forecast {
        val root = Json.parseToJsonElement(json).jsonObject
        root["error"]?.jsonPrimitive?.let { if (it.content == "true") error(root["reason"]?.jsonPrimitive?.content ?: "provider error") }
        val current = root.getValue("current").jsonObject
        val daily = root.getValue("daily").jsonObject
        fun nums(key: String) = daily[key]?.jsonArray?.map { it.jsonPrimitive.doubleOrNull } ?: emptyList()
        val codes = nums("weather_code")
        val highs = nums("temperature_2m_max")
        val lows = nums("temperature_2m_min")
        val precip = nums("precipitation_probability_max")
        val sunrises = nums("sunrise")
        val sunsets = nums("sunset")
        val days = codes.indices.map { i ->
            ForecastDay(
                code = codes[i]?.toInt() ?: 0,
                high = highs.getOrNull(i)?.toInt() ?: 0,
                low = lows.getOrNull(i)?.toInt() ?: 0,
                precipProbability = precip.getOrNull(i)?.toInt(),
                sunrise = sunrises.getOrNull(i)?.toLong(),
                sunset = sunsets.getOrNull(i)?.toLong(),
            )
        }
        require(days.isNotEmpty()) { "no daily forecast" }
        val hourlyBlock = root["hourly"]?.jsonObject
        val hours = hourlyBlock?.let { h ->
            val times = h["time"]?.jsonArray?.map { it.jsonPrimitive.doubleOrNull?.toLong() } ?: emptyList()
            val temps = h["temperature_2m"]?.jsonArray?.map { it.jsonPrimitive.doubleOrNull } ?: emptyList()
            val hcodes = h["weather_code"]?.jsonArray?.map { it.jsonPrimitive.doubleOrNull } ?: emptyList()
            val pops = h["precipitation_probability"]?.jsonArray?.map { it.jsonPrimitive.doubleOrNull } ?: emptyList()
            val mm = h["precipitation"]?.jsonArray?.map { it.jsonPrimitive.doubleOrNull } ?: emptyList()
            times.indices.mapNotNull { i ->
                val t = times[i] ?: return@mapNotNull null
                ForecastHour(
                    t, temps.getOrNull(i)?.toInt() ?: return@mapNotNull null, hcodes.getOrNull(i)?.toInt() ?: 0,
                    precipProbability = pops.getOrNull(i)?.toInt(), precipMm = mm.getOrNull(i),
                )
            }
        } ?: emptyList()
        return Forecast(
            sunriseEpoch = days.first().sunrise,
            sunsetEpoch = days.first().sunset,
            hourly = hours,
            currentTemp = current.getValue("temperature_2m").jsonPrimitive.double.toInt(),
            feelsLike = current["apparent_temperature"]?.jsonPrimitive?.doubleOrNull?.toInt(),
            currentCode = current.getValue("weather_code").jsonPrimitive.int,
            windSpeed = current["wind_speed_10m"]?.jsonPrimitive?.doubleOrNull?.toInt(),
            windDirection = current["wind_direction_10m"]?.jsonPrimitive?.intOrNull,
            utcOffsetSeconds = root["utc_offset_seconds"]?.jsonPrimitive?.intOrNull ?: 0,
            days = days,
        )
    }

    private val kotlinx.serialization.json.JsonPrimitive.double get() = content.toDouble()
    private val kotlinx.serialization.json.JsonPrimitive.int get() = content.toDouble().toInt()
}

/** WMO weather interpretation codes, as Open-Meteo reports them. */
object WmoCode {
    /** Short description for the watch (the firmware shows at most 32 characters). */
    fun describe(code: Int): String = when (code) {
        0 -> "Clear"
        1 -> "Mostly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing drizzle"
        61 -> "Light rain"
        63 -> "Rain"
        65 -> "Heavy rain"
        66, 67 -> "Freezing rain"
        71 -> "Light snow"
        73 -> "Snow"
        75 -> "Heavy snow"
        77 -> "Snow grains"
        80 -> "Light showers"
        81 -> "Showers"
        82 -> "Heavy showers"
        85 -> "Snow showers"
        86 -> "Heavy snow showers"
        95 -> "Thunderstorm"
        96, 99 -> "Thunderstorm with hail"
        else -> "Unknown"
    }

    /** The watch's icon set is small; map every code onto it. */
    fun icon(code: Int): WeatherIcon = when (code) {
        0 -> WeatherIcon.Sun
        1, 2 -> WeatherIcon.PartlyCloudy
        3, 45, 48 -> WeatherIcon.Cloudy
        51, 53, 55, 56, 57, 61, 63, 80, 81 -> WeatherIcon.LightRain
        65, 82, 95, 96, 99 -> WeatherIcon.HeavyRain
        66, 67 -> WeatherIcon.RainAndSnow
        71, 73, 77, 85 -> WeatherIcon.LightSnow
        75, 86 -> WeatherIcon.HeavySnow
        else -> WeatherIcon.Generic
    }
}

/** Mirrors the watch firmware's weather icons without exposing libpebble3's enum to the UI/tests. */
enum class WeatherIcon { Sun, PartlyCloudy, Cloudy, LightRain, HeavyRain, LightSnow, HeavySnow, RainAndSnow, Generic }


/**
 * Reverse geocoding for phones without a system geocoder (no Google services). OpenStreetMap's
 * Nominatim: open data, no key. Usage policy asks for an identifying User-Agent and light use;
 * Agate asks once per place and caches the answer.
 */
object Nominatim {
    const val ATTRIBUTION = "© OpenStreetMap contributors"

    fun url(latitude: Double, longitude: Double): String =
        "https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=10&accept-language=${languageTag()}" +
            "&lat=${decimal(latitude, 4)}&lon=${decimal(longitude, 4)}"

    fun searchUrl(query: String): String =
        "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=6&accept-language=${languageTag()}" +
            "&q=${urlEncode(query)}"

    /** Search hits as places: the short name, then the last part of the address for context. */
    fun parseSearch(json: String): List<WeatherPlace> =
        Json.parseToJsonElement(json).jsonArray.mapNotNull { hit ->
            val o = hit.jsonObject
            val lat = o["lat"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: return@mapNotNull null
            val lon = o["lon"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: return@mapNotNull null
            val display = o["display_name"]?.jsonPrimitive?.content.orEmpty()
            val short = o["name"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: display.substringBefore(',')
            val context = display.split(',').map { it.trim() }.filter { it.isNotEmpty() && it != short }
            place(lat, lon, (listOf(short) + context.takeLast(1)).joinToString(", "))
        }.distinctBy { it.name }

    /** "12.34, -56.78" typed by hand. */
    fun parseCoordinates(text: String): WeatherPlace? {
        val m = Regex("\\s*(-?\\d{1,2}(?:\\.\\d+)?)\\s*[, ]\\s*(-?\\d{1,3}(?:\\.\\d+)?)\\s*").matchEntire(text) ?: return null
        val lat = m.groupValues[1].toDouble()
        val lon = m.groupValues[2].toDouble()
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return place(lat, lon, "${decimal(lat, 3)}, ${decimal(lon, 3)}")
    }

    /** Same coordinates, same id, so adding a place twice replaces it. */
    private fun place(lat: Double, lon: Double, name: String) = WeatherPlace(
        id = Uuid.fromLongs(round4(lat).toRawBits(), round4(lon).toRawBits()).toString(),
        name = name, latitude = lat, longitude = lon,
    )

    /** The most local name that is still a place people recognise. */
    fun parsePlace(json: String): String? {
        val root = Json.parseToJsonElement(json).jsonObject
        val address = root["address"]?.jsonObject ?: return null
        return listOf("city", "town", "village", "municipality", "suburb", "county", "state")
            .firstNotNullOfOrNull { address[it]?.jsonPrimitive?.content?.takeIf { v -> v.isNotBlank() } }
    }
}


private fun round4(d: Double): Double = kotlin.math.round(d * 10_000) / 10_000

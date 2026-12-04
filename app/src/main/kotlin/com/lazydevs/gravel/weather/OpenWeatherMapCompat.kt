package com.lazydevs.gravel.weather

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.net.URI
import java.net.URLDecoder
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * OpenWeatherMap 2.5 as many old watchfaces still call it, answered from Open-Meteo data. Only
 * the fields those faces read are filled; counts that Open-Meteo does not give are zero, as the
 * Core Devices app does. Pure, so the shapes can be unit-tested.
 */
object OpenWeatherMapCompat {
    enum class Units { Standard, Metric, Imperial }
    enum class Kind { Weather, Forecast }

    data class Request(
        val kind: Kind,
        val latitude: Double?,
        val longitude: Double?,
        /** `q=` city text when the face did not send coordinates. */
        val query: String?,
        val units: Units,
        val lang: String?,
    ) {
        val fahrenheit get() = units == Units.Imperial
    }

    /** Null when this is not a 2.5 `weather` or `forecast` call Gravel knows how to answer. */
    fun parseRequest(url: String): Request? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        if (!uri.host.equals("api.openweathermap.org", ignoreCase = true)) return null
        val kind = when (uri.path?.lowercase()) {
            "/data/2.5/weather" -> Kind.Weather
            "/data/2.5/forecast" -> Kind.Forecast
            else -> return null
        }
        val params = (uri.rawQuery ?: "").split('&').filter { it.isNotEmpty() }.associate { part ->
            val key = part.substringBefore('=').lowercase()
            val value = runCatching { URLDecoder.decode(part.substringAfter('=', ""), "UTF-8") }.getOrDefault("")
            key to value
        }
        if (params["mode"] != null && !params["mode"].equals("json", ignoreCase = true)) return null
        val lat = params["lat"]?.toDoubleOrNull()
        val lon = params["lon"]?.toDoubleOrNull()
        val query = params["q"]?.takeIf { it.isNotBlank() }
        if ((lat == null || lon == null) && query == null) return null
        val units = when (params["units"]?.lowercase()) {
            "metric" -> Units.Metric
            "imperial" -> Units.Imperial
            else -> Units.Standard
        }
        return Request(kind, lat, lon, query, units, params["lang"])
    }

    fun weatherJson(req: Request, latitude: Double, longitude: Double, forecast: Forecast, placeName: String, nowSecs: Long): String {
        val night = isNight(nowSecs, forecast)
        return buildJsonObject {
            put("coord", buildJsonObject { put("lon", longitude); put("lat", latitude) })
            put("weather", buildJsonArray { add(condition(forecast.currentCode, night)) })
            put("base", "stations")
            put("main", mainBlock(req, forecast.currentTemp, forecast.feelsLike ?: forecast.currentTemp, forecast.today.low, forecast.today.high))
            put("visibility", 10000)
            put("wind", buildJsonObject { put("speed", forecast.windSpeed?.toDouble() ?: 0.0); put("deg", forecast.windDirection ?: 0) })
            put("clouds", buildJsonObject { put("all", 0) })
            put("dt", nowSecs)
            put("sys", buildJsonObject {
                put("type", 0); put("id", 0); put("country", "")
                put("sunrise", forecast.sunriseEpoch ?: 0L); put("sunset", forecast.sunsetEpoch ?: 0L)
            })
            put("timezone", forecast.utcOffsetSeconds)
            put("id", 0)
            put("name", placeName)
            put("cod", 200)
        }.toString()
    }

    /** The 5-day / 3-hour list, built from Open-Meteo's hourly series. */
    fun forecastJson(req: Request, latitude: Double, longitude: Double, forecast: Forecast, placeName: String, nowSecs: Long): String {
        val slots = forecast.hourly.filter { it.epoch >= nowSecs - 3 * 3600 && (it.epoch / 3600) % 3 == 0L }.take(40)
        val list: JsonArray = buildJsonArray {
            slots.forEach { h ->
                add(buildJsonObject {
                    put("dt", h.epoch)
                    put("main", mainBlock(req, h.temp, h.temp, h.temp, h.temp))
                    put("weather", buildJsonArray { add(condition(h.code, isNight(h.epoch, forecast))) })
                    put("clouds", buildJsonObject { put("all", 0) })
                    put("wind", buildJsonObject { put("speed", 0.0); put("deg", 0) })
                    put("visibility", 10000)
                    put("pop", 0.0)
                    put("sys", buildJsonObject { put("pod", if (isNight(h.epoch, forecast)) "n" else "d") })
                    put("dt_txt", UTC_TEXT.format(Instant.ofEpochSecond(h.epoch)))
                })
            }
        }
        return buildJsonObject {
            put("cod", "200")
            put("message", 0)
            put("cnt", slots.size)
            put("list", list)
            put("city", buildJsonObject {
                put("id", 0); put("name", placeName)
                put("coord", buildJsonObject { put("lat", latitude); put("lon", longitude) })
                put("country", ""); put("population", 0); put("timezone", forecast.utcOffsetSeconds)
                put("sunrise", forecast.sunriseEpoch ?: 0L); put("sunset", forecast.sunsetEpoch ?: 0L)
            })
        }.toString()
    }

    private fun mainBlock(req: Request, temp: Int, feelsLike: Int, low: Int, high: Int): JsonObject = buildJsonObject {
        put("temp", req.units.convert(temp)); put("feels_like", req.units.convert(feelsLike))
        put("temp_min", req.units.convert(low)); put("temp_max", req.units.convert(high))
        put("pressure", 1013); put("humidity", 0)
    }

    /** Open-Meteo is asked in °C or °F; only Kelvin needs arithmetic. */
    private fun Units.convert(temp: Int): Double = if (this == Units.Standard) temp + 273.15 else temp.toDouble()

    private fun isNight(epoch: Long, f: Forecast): Boolean {
        val rise = f.sunriseEpoch ?: return false
        val set = f.sunsetEpoch ?: return false
        val day = (epoch - rise) / 86400 * 86400
        return epoch < rise + day || epoch > set + day
    }

    /** OpenWeatherMap condition codes, from the WMO code Open-Meteo gives us. */
    internal fun condition(wmo: Int, night: Boolean): JsonObject {
        val (id, main, icon) = when (wmo) {
            0 -> Triple(800, "Clear", "01")
            1 -> Triple(801, "Clouds", "02")
            2 -> Triple(802, "Clouds", "03")
            3 -> Triple(804, "Clouds", "04")
            45, 48 -> Triple(741, "Fog", "50")
            51, 53, 55, 56, 57 -> Triple(300, "Drizzle", "09")
            61, 80 -> Triple(500, "Rain", "10")
            63, 81 -> Triple(501, "Rain", "10")
            65, 82 -> Triple(502, "Rain", "10")
            66, 67 -> Triple(511, "Rain", "13")
            71, 77, 85 -> Triple(600, "Snow", "13")
            73 -> Triple(601, "Snow", "13")
            75, 86 -> Triple(602, "Snow", "13")
            95 -> Triple(211, "Thunderstorm", "11")
            96, 99 -> Triple(212, "Thunderstorm", "11")
            else -> Triple(800, "Clear", "01")
        }
        return buildJsonObject {
            put("id", id); put("main", main)
            put("description", WmoCode.describe(wmo).lowercase(Locale.ROOT))
            put("icon", icon + if (night) "n" else "d")
        }
    }

    private val UTC_TEXT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT).withZone(ZoneOffset.UTC)
}

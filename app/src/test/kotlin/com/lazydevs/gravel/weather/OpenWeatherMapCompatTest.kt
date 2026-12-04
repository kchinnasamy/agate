package com.lazydevs.gravel.weather

import io.rebble.libpebblecommon.js.InterceptResponse
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class OpenWeatherMapCompatTest {
    private val forecast = Forecast(
        currentTemp = 20, feelsLike = 19, currentCode = 61, windSpeed = 5, windDirection = 180, utcOffsetSeconds = 3600,
        days = listOf(ForecastDay(61, 24, 15, 60), ForecastDay(0, 26, 16, 0)),
        sunriseEpoch = 1_700_000_000L + 6 * 3600, sunsetEpoch = 1_700_000_000L + 18 * 3600,
        hourly = (0 until 48).map { ForecastHour(1_700_000_000L / 3600 * 3600 + it * 3600L, 10 + it % 5, if (it % 7 == 0) 3 else 0) },
    )

    @Test
    fun `recognises the calls old faces make, case and scheme aside`() {
        val w = OpenWeatherMapCompat.parseRequest("http://api.openweathermap.org/data/2.5/weather?APPID=dead&lat=48.85&lon=2.35&units=metric&lang=de")
        assertNotNull(w)
        assertEquals(OpenWeatherMapCompat.Kind.Weather, w.kind)
        assertEquals(OpenWeatherMapCompat.Units.Metric, w.units)
        assertEquals("de", w.lang)
        val f = OpenWeatherMapCompat.parseRequest("https://api.openweathermap.org/data/2.5/forecast?q=Paris&appid=x")
        assertEquals(OpenWeatherMapCompat.Kind.Forecast, f?.kind)
        assertEquals("Paris", f?.query)
        assertEquals(OpenWeatherMapCompat.Units.Standard, f?.units)
        assertNull(OpenWeatherMapCompat.parseRequest("https://api.openweathermap.org/data/3.0/onecall?lat=1&lon=2"))
        assertNull(OpenWeatherMapCompat.parseRequest("https://api.openweathermap.org/data/2.5/weather?appid=x"))
        assertNull(OpenWeatherMapCompat.parseRequest("https://example.org/data/2.5/weather?lat=1&lon=2"))
    }

    @Test
    fun `current conditions carry the unit the face asked for`() {
        val req = OpenWeatherMapCompat.parseRequest("https://api.openweathermap.org/data/2.5/weather?lat=48.85&lon=2.35&appid=x")!!
        val json = Json.parseToJsonElement(OpenWeatherMapCompat.weatherJson(req, 48.85, 2.35, forecast, "Paris", 1_700_000_000L + 12 * 3600)).jsonObject
        assertEquals(293.15, json["main"]!!.jsonObject["temp"]!!.jsonPrimitive.content.toDouble(), 0.001, "standard = Kelvin")
        assertEquals(500, json["weather"]!!.jsonArray[0].jsonObject["id"]!!.jsonPrimitive.content.toInt())
        assertEquals("10d", json["weather"]!!.jsonArray[0].jsonObject["icon"]!!.jsonPrimitive.content)
        assertEquals("Paris", json["name"]!!.jsonPrimitive.content)
        assertEquals(200, json["cod"]!!.jsonPrimitive.content.toInt())
        val metric = req.copy(units = OpenWeatherMapCompat.Units.Metric)
        val m = Json.parseToJsonElement(OpenWeatherMapCompat.weatherJson(metric, 48.85, 2.35, forecast, "Paris", 1_700_000_000L)).jsonObject
        assertEquals(20.0, m["main"]!!.jsonObject["temp"]!!.jsonPrimitive.content.toDouble(), 0.001)
        assertEquals("10n", m["weather"]!!.jsonArray[0].jsonObject["icon"]!!.jsonPrimitive.content, "before sunrise is night")
    }

    @Test
    fun `forecast is a 3-hourly list with the city block`() {
        val req = OpenWeatherMapCompat.parseRequest("https://api.openweathermap.org/data/2.5/forecast?lat=48.85&lon=2.35&appid=x&units=metric")!!
        val json = Json.parseToJsonElement(OpenWeatherMapCompat.forecastJson(req, 48.85, 2.35, forecast, "Paris", 1_700_000_000L)).jsonObject
        val list = json["list"]!!.jsonArray
        assertTrue(list.size in 14..17, "48 hours in 3-hour steps, got ${list.size}")
        val dts = list.map { it.jsonObject["dt"]!!.jsonPrimitive.content.toLong() }
        assertTrue(dts.zipWithNext().all { (a, b) -> b - a == 3 * 3600L })
        assertTrue(list[0].jsonObject["dt_txt"]!!.jsonPrimitive.content.matches(Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:00:00")))
        assertEquals("Paris", json["city"]!!.jsonObject["name"]!!.jsonPrimitive.content)
    }

    @Test
    fun `interceptor passes a working key through and replaces a refused one`() = runTest {
        var realStatus = 200
        val sample = """{"utc_offset_seconds":3600,"current":{"temperature_2m":20.4,"apparent_temperature":19.1,"weather_code":61,"wind_speed_10m":5.2,"wind_direction_10m":180},
            "daily":{"weather_code":[61,0],"temperature_2m_max":[24.1,26.0],"temperature_2m_min":[15.2,16.0],"precipitation_probability_max":[60,0],"sunrise":[1700021600,1700108000],"sunset":[1700064800,1700151200]}}"""
        val interceptor = OpenWeatherMapInterceptor(
            enabled = { true },
            realGet = { realStatus to "{\"real\":true}" },
            fetch = { sample },
            geocode = { WeatherPlace("1", "Paris, France", 48.85, 2.35) },
            placeName = { _, _ -> "Paris" },
            now = { 1_700_000_000L },
        )
        val url = "http://api.openweathermap.org/data/2.5/weather?APPID=dead&lat=48.85&lon=2.35&units=metric"
        assertTrue(interceptor.shouldIntercept(url))
        assertEquals(InterceptResponse("{\"real\":true}", 200), interceptor.onIntercepted(url, "GET", null, Uuid.random()))
        realStatus = 401
        val replaced = interceptor.onIntercepted(url, "GET", null, Uuid.random())
        assertEquals(200, replaced.status)
        assertEquals("Paris", Json.parseToJsonElement(replaced.result).jsonObject["name"]!!.jsonPrimitive.content)
        val byCity = interceptor.onIntercepted("http://api.openweathermap.org/data/2.5/weather?APPID=dead&q=Paris", "GET", null, Uuid.random())
        assertEquals(200, byCity.status)
    }
}

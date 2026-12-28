package com.lazydevs.agate.plugins

import io.rebble.libpebblecommon.connection.FakeLibPebble
import io.rebble.libpebblecommon.database.entity.WeatherAppEntry
import io.rebble.libpebblecommon.plugin.SourceShapeNames
import io.rebble.libpebblecommon.weather.WeatherDailyForecast
import io.rebble.libpebblecommon.weather.WeatherHourlyForecast
import io.rebble.libpebblecommon.weather.WeatherType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class AgatePluginsTest {
    private fun entry(
        windMph: Int? = null,
        days: List<WeatherDailyForecast>? = null,
        utcOffsetMin: Int? = null,
        updated: Long = 0,
        today: List<WeatherHourlyForecast>? = null,
        tomorrow: List<WeatherHourlyForecast>? = null,
    ) = WeatherAppEntry(
        key = Uuid.parse("11111111-2222-3333-4444-555555555555"),
        currentTemp = 21, currentWeatherType = WeatherType.PartlyCloudy.code,
        todayHighTemp = 24, todayLowTemp = 12,
        tomorrowWeatherType = WeatherType.Sun.code, tomorrowHighTemp = 25, tomorrowLowTemp = 13,
        lastUpdateTimeUtcSecs = updated, isCurrentLocation = true, locationName = "Home", forecastShort = "Clouds clearing later",
        todayWindSpeed = windMph, dailyForecast = days, locationUtcOffsetMin = utcOffsetMin,
        todayHourly = today, tomorrowHourly = tomorrow,
    )

    private fun series(props: Map<String, Map<String, JsonElement>>, property: String) =
        props.getValue(property).getValue(SourceShapeNames.SERIES).jsonObject

    private fun values(series: kotlinx.serialization.json.JsonObject, shape: String) =
        series.getValue(shape).jsonObject.getValue("values").jsonArray.map { it.jsonPrimitive.content }

    private fun text(props: Map<String, Map<String, kotlinx.serialization.json.JsonElement>>, property: String, shape: String = SourceShapeNames.SHORT_TEXT) =
        props.getValue(property).getValue(shape).jsonObject["text"]!!.jsonPrimitive.content

    @Test
    fun `weather serves current conditions in the user's units and leaves out what the forecast lacked`() {
        val props = WeatherPlugin.instance(entry(), "°C", imperial = false).properties
        assertEquals("Home", text(props, "name"))
        assertEquals("21°C", text(props, "temperature"))
        assertEquals("21°C", text(props, "feels_like"), "falls back to the current temperature")
        assertEquals("24°C", text(props, "high"))
        assertEquals("Partly cloudy", text(props, "condition"))
        assertEquals("Clouds clearing later", text(props, "condition", SourceShapeNames.LONG_TEXT))
        assertEquals("partly_cloudy", text(props, "condition_code", SourceShapeNames.LONG_TEXT))
        assertFalse("wind_speed" in props || "humidity" in props || "sunrise" in props)
        assertFalse(props.keys.any { it.startsWith("daily_") || it.startsWith("hourly_") }, "no series without a forecast")
    }

    @Test
    fun `daily series use Core's names, start at local midnight and put tomorrow at index 1`() {
        val days = listOf(
            WeatherDailyForecast(24, 12, WeatherType.PartlyCloudy, precipProbability = 10, sunriseUtcSecs = 1000, sunsetUtcSecs = 2000),
            WeatherDailyForecast(25, 13, WeatherType.LightRain, precipProbability = 80, sunriseUtcSecs = 1100, sunsetUtcSecs = 2100),
        )
        // 2026-12-28 15:00 UTC is 07:00 at UTC-8, so the day began at 08:00 UTC.
        val updated = 1_798_470_000L
        val props = WeatherPlugin.instance(entry(days = days, utcOffsetMin = -480, updated = updated), "°C", imperial = false).properties
        val high = series(props, "daily_high")
        assertEquals(1_798_444_800L, high.getValue("start").jsonPrimitive.long)
        assertEquals(86_400L, high.getValue("stepSec").jsonPrimitive.long)
        assertEquals(listOf("24°C", "25°C"), values(high, "shortText"))
        assertEquals(listOf("13.0"), values(series(props, "daily_low"), "numericValue").drop(1))
        assertEquals(listOf("partly_cloudy", "light_rain"), values(series(props, "daily_condition_code"), "longText"))
        assertEquals(listOf("Partly cloudy", "Light rain"), values(series(props, "daily_condition"), "shortText"))
        assertEquals(listOf("10%", "80%"), values(series(props, "daily_precipitation"), "shortText"))
        assertEquals(listOf("1100"), values(series(props, "daily_sunrise"), "timestamp").drop(1))
        assertEquals(1000L, props.getValue("sunrise").getValue(SourceShapeNames.TIMESTAMP).jsonObject.getValue("value").jsonPrimitive.long)
    }

    @Test
    fun `hourly series run from local midnight through tomorrow and skip precipitation the forecast lacked`() {
        val today = List(24) { WeatherHourlyForecast(WeatherType.Sun, temp = it.toByte(), precipProbability = it) }
        val tomorrow = List(24) { WeatherHourlyForecast(WeatherType.LightRain, temp = (30 + it).toByte(), precipProbability = 50) }
        val props = WeatherPlugin.instance(entry(utcOffsetMin = -480, updated = 1_798_470_000L, today = today, tomorrow = tomorrow), "°C", imperial = false).properties
        val temps = series(props, "hourly_temperature")
        assertEquals(1_798_444_800L, temps.getValue("start").jsonPrimitive.long)
        assertEquals(3600L, temps.getValue("stepSec").jsonPrimitive.long)
        val text = values(temps, "shortText")
        assertEquals(48, text.size)
        assertEquals("15°C", text[15])
        assertEquals("30°C", text[24], "index 24 is tomorrow at midnight")
        assertEquals("light_rain", values(series(props, "hourly_condition_code"), "longText")[24])
        assertEquals("Sunny", values(series(props, "hourly_condition"), "shortText")[0])
        assertEquals("50%", values(series(props, "hourly_precipitation"), "shortText")[30])
        assertFalse("hourly_precipitation_amount" in props)
    }

    @Test
    fun `wind is labelled in the user's unit`() {
        assertEquals("10 mph", text(WeatherPlugin.instance(entry(windMph = 10), "°F", imperial = true).properties, "wind_speed"))
        assertEquals("16 km/h", text(WeatherPlugin.instance(entry(windMph = 10), "°C", imperial = false).properties, "wind_speed"))
    }

    @Test
    fun `units follow the settings`() {
        assertEquals(
            mapOf("locale" to "en-US", "temperature" to "°F", "distance" to "mi", "wind_speed" to "mph", "pressure" to "inHg", "precipitation" to "in", "clock" to "12h"),
            PreferencesPlugin.units(imperial = true, fahrenheit = true, clock24h = false, locale = "en-US"),
        )
        assertEquals("°C", PreferencesPlugin.units(imperial = true, fahrenheit = false, clock24h = true, locale = "en-GB")["temperature"])
    }

    @Test
    fun `complications are the default slots, numbered from zero`() = runTest {
        val plugin = PreferencesPlugin(FakeLibPebble(), flowOf(false))
        val envelope = plugin.observe("preferences", "complications", null, null, null).first()
        assertEquals(listOf("0", "1", "2", "3"), envelope.instances.map { it.instanceId })
        assertEquals("weather", text(envelope.instances[0].properties, "category"))
        assertEquals("battery_level", text(envelope.instances[1].properties, "property"))
        assertEquals(PreferencesPlugin.UUID.toString(), envelope.pluginUuid)
        assertFalse(plugin.serves("weather", "location"))
        assertTrue(WeatherPlugin(FakeLibPebble(), flowOf(false)).serves("weather", "location"))
    }

    @Test
    fun `same uuids as the Core Devices app, so faces find them`() {
        assertEquals("00000000-0000-0000-0001-000000000009", PreferencesPlugin.UUID.toString())
        assertEquals("00000000-0000-0000-0001-000000000002", WeatherPlugin.UUID.toString())
    }
}

package com.lazydevs.agate.weather

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class OpenMeteoTest {
    private val sample = """
        {"latitude":37.87,"longitude":-122.27,"utc_offset_seconds":-28800,
         "current":{"time":"2026-12-02T01:30","temperature_2m":12.4,"apparent_temperature":10.1,"weather_code":3,"wind_speed_10m":7.6,"wind_direction_10m":250},
         "daily":{"time":["2026-12-02","2026-12-03","2026-12-04"],"weather_code":[3,61,0],
                  "temperature_2m_max":[15.2,13.0,16.8],"temperature_2m_min":[8.1,9.4,7.0],
                  "precipitation_probability_max":[5,80,null],
                  "sunrise":[1796225000,1796311400],"sunset":[1796261000,1796347400]}}
    """.trimIndent()

    @Test
    fun `parses current conditions and daily forecast`() {
        val f = OpenMeteo.parse(sample)
        assertEquals(12, f.currentTemp)
        assertEquals(10, f.feelsLike)
        assertEquals(3, f.currentCode)
        assertEquals(7, f.windSpeed)
        assertEquals(250, f.windDirection)
        assertEquals(-28800, f.utcOffsetSeconds)
        assertEquals(3, f.days.size)
        assertEquals(ForecastDay(3, 15, 8, 5, 1796225000, 1796261000), f.today)
        assertEquals(ForecastDay(61, 13, 9, 80, 1796311400, 1796347400), f.tomorrow)
        assertEquals(null, f.days[2].precipProbability)
        assertEquals(1796311400L, f.tomorrow.sunrise)
        assertEquals(1796347400L, f.tomorrow.sunset)
        assertEquals(null, f.days[2].sunrise)
        assertEquals(1796225000L, f.sunriseEpoch)
    }

    @Test
    fun `parses hourly temperature, condition and precipitation`() {
        val json = sample.replace(
            "\"daily\":",
            "\"hourly\":{\"time\":[1796198400,1796202000],\"temperature_2m\":[9.6,8.2],\"weather_code\":[3,61],\"precipitation_probability\":[10,null],\"precipitation\":[0.0,1.24]},\"daily\":",
        )
        assertEquals(
            listOf(ForecastHour(1796198400, 9, 3, 10, 0.0), ForecastHour(1796202000, 8, 61, null, 1.24)),
            OpenMeteo.parse(json).hourly,
        )
    }

    @Test
    fun `provider errors and empty forecasts are rejected`() {
        assertFailsWith<IllegalStateException> { OpenMeteo.parse("""{"error":true,"reason":"Latitude must be in range"}""") }
        assertFailsWith<IllegalArgumentException> { OpenMeteo.parse("""{"current":{"temperature_2m":1,"weather_code":0},"daily":{"weather_code":[]}}""") }
    }

    @Test
    fun `url requests the fields we parse and the right unit`() {
        val c = OpenMeteo.url(37.87123, -122.27, fahrenheit = false)
        val f = OpenMeteo.url(37.87123, -122.27, fahrenheit = true)
        assertTrue(c.startsWith("https://api.open-meteo.com/v1/forecast?latitude=37.8712&longitude=-122.2700"))
        assertTrue("temperature_unit" !in c)
        assertTrue("temperature_unit=fahrenheit" in f)
        listOf("temperature_2m", "weather_code", "temperature_2m_max", "temperature_2m_min", "timezone=auto", "hourly=temperature_2m,weather_code,precipitation_probability,precipitation").forEach { assertTrue(it in c, it) }
    }

    @Test
    fun `every WMO code maps to an icon and a short description`() {
        val known = listOf(0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 71, 73, 75, 77, 80, 81, 82, 85, 86, 95, 96, 99)
        known.forEach { code ->
            assertTrue(WmoCode.describe(code) != "Unknown", "code $code")
            assertTrue(WmoCode.describe(code).length <= 32)
        }
        assertEquals(WeatherIcon.Sun, WmoCode.icon(0))
        assertEquals(WeatherIcon.HeavyRain, WmoCode.icon(95))
        assertEquals(WeatherIcon.RainAndSnow, WmoCode.icon(66))
        assertEquals(WeatherIcon.Generic, WmoCode.icon(123))
    }

    @Test
    fun `nominatim place picks the most local recognisable name`() {
        assertEquals("Berkeley", Nominatim.parsePlace("""{"address":{"suburb":"Elmwood","city":"Berkeley","county":"Alameda County","state":"California"}}"""))
        assertEquals("Alameda County", Nominatim.parsePlace("""{"address":{"county":"Alameda County","state":"California"}}"""))
        assertEquals(null, Nominatim.parsePlace("""{"error":"Unable to geocode"}"""))
        assertTrue(Nominatim.url(37.87123, -122.27).contains("lat=37.8712&lon=-122.2700"))
    }
}

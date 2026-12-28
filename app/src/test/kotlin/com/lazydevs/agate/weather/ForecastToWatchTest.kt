package com.lazydevs.agate.weather

import com.lazydevs.agate.weather.DefaultWeatherRepository.Companion.toWatch
import io.rebble.libpebblecommon.weather.WeatherType
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class ForecastToWatchTest {
    @Test
    fun `hours split at local midnight into today and tomorrow, and sun times reach each day`() {
        val forecast = Forecast(
            currentTemp = 20, feelsLike = null, currentCode = 0, windSpeed = null, windDirection = null, utcOffsetSeconds = 0,
            days = listOf(ForecastDay(0, 24, 12, 10, sunrise = 100, sunset = 200), ForecastDay(61, 20, 11, 80, sunrise = 300, sunset = 400)),
            hourly = List(60) { ForecastHour(it * 3600L, temp = if (it == 0) 200 else it, code = if (it < 24) 0 else 61, precipMm = 0.5) },
        )
        val watch = forecast.toWatch(Uuid.random(), "Home", 0.0, 0.0, isCurrent = true, nowMillis = 0)
        assertEquals(24, watch.todayHourly.size)
        assertEquals(24, watch.tomorrowHourly.size)
        assertEquals(127, watch.todayHourly[0].temp.toInt(), "clamped to what the watch can hold")
        assertEquals(24, watch.tomorrowHourly[0].temp.toInt())
        assertEquals(WeatherType.LightRain, watch.tomorrowHourly[0].weatherType)
        assertEquals(0.5, watch.todayHourly[5].precipMm)
        assertEquals(listOf(300L, 400L), watch.dailyForecast!![1].let { listOf(it.sunriseUtcSecs, it.sunsetUtcSecs) })
    }
}

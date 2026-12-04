package com.lazydevs.gravel.weather

import co.touchlab.kermit.Logger
import io.rebble.libpebblecommon.js.HttpInterceptor
import io.rebble.libpebblecommon.js.InterceptResponse
import kotlin.uuid.Uuid

/**
 * Keeps old watchfaces' weather alive. Their PebbleKit JS calls OpenWeatherMap 2.5 with keys
 * that died years ago; the real call is still made first, and only a refusal (401, or no
 * answer) is replaced with the same JSON built from Open-Meteo. Same behaviour as the Core
 * Devices app's "Pebble weather service when apps are broken".
 */
class OpenWeatherMapInterceptor(
    private val enabled: () -> Boolean,
    /** Status code and body of a plain GET, without throwing on 4xx/5xx. */
    private val realGet: suspend (url: String) -> Pair<Int, String>,
    private val fetch: suspend (url: String) -> String,
    /** Coordinates for a `q=` city text; null when nothing matched. */
    private val geocode: suspend (query: String) -> WeatherPlace?,
    private val placeName: suspend (latitude: Double, longitude: Double) -> String?,
    private val now: () -> Long = { kotlin.time.Clock.System.now().epochSeconds },
) : HttpInterceptor {

    override fun shouldIntercept(url: String): Boolean = enabled() && OpenWeatherMapCompat.parseRequest(url) != null

    override suspend fun onIntercepted(url: String, method: String, body: String?, appUuid: Uuid): InterceptResponse {
        val request = OpenWeatherMapCompat.parseRequest(url) ?: return InterceptResponse.ERROR
        val real = runCatching { realGet(url) }.getOrNull()
        if (real != null && real.first in 200..299) return InterceptResponse(real.second, real.first)
        if (real != null && real.first != 401) {
            Logger.withTag(TAG).d("OpenWeatherMap answered ${real.first}; not replacing")
            return InterceptResponse(real.second, real.first)
        }
        Logger.withTag(TAG).i("OpenWeatherMap refused (${real?.first ?: "no answer"}); answering ${request.kind} from Open-Meteo")
        return runCatching { answer(request) }.getOrElse {
            Logger.withTag(TAG).w("could not answer weather request: $it"); InterceptResponse.ERROR
        }
    }

    private suspend fun answer(req: OpenWeatherMapCompat.Request): InterceptResponse {
        val (lat, lon, nameFromQuery) = when {
            req.latitude != null && req.longitude != null -> Triple(req.latitude, req.longitude, null)
            else -> geocode(req.query!!)?.let { Triple(it.latitude, it.longitude, it.name) } ?: return InterceptResponse("", 404)
        }
        val forecast = OpenMeteo.parse(
            fetch(OpenMeteo.url(lat, lon, req.fahrenheit, hourly = req.kind == OpenWeatherMapCompat.Kind.Forecast, windMetresPerSecond = req.units != OpenWeatherMapCompat.Units.Imperial)),
        )
        val name = nameFromQuery?.substringBefore(',') ?: runCatching { placeName(lat, lon) }.getOrNull() ?: ""
        val json = when (req.kind) {
            OpenWeatherMapCompat.Kind.Weather -> OpenWeatherMapCompat.weatherJson(req, lat, lon, forecast, name, now())
            OpenWeatherMapCompat.Kind.Forecast -> OpenWeatherMapCompat.forecastJson(req, lat, lon, forecast, name, now())
        }
        return InterceptResponse(json, 200)
    }

    private companion object {
        const val TAG = "GravelWeather"
    }
}

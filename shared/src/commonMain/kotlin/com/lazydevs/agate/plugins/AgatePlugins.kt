package com.lazydevs.agate.plugins

import androidx.compose.ui.text.intl.Locale
import io.rebble.libpebblecommon.connection.ConnectedWatchInfo
import io.rebble.libpebblecommon.connection.LibPebble
import io.rebble.libpebblecommon.database.entity.BoolWatchPref
import io.rebble.libpebblecommon.database.entity.WeatherAppEntry
import io.rebble.libpebblecommon.plugin.BooleanShape
import io.rebble.libpebblecommon.plugin.IconPixelSize
import io.rebble.libpebblecommon.plugin.LongTextShape
import io.rebble.libpebblecommon.plugin.NativePlugin
import io.rebble.libpebblecommon.plugin.NumericSeries
import io.rebble.libpebblecommon.plugin.NumericValueShape
import io.rebble.libpebblecommon.plugin.PluginPermission
import io.rebble.libpebblecommon.plugin.PluginPermissions
import io.rebble.libpebblecommon.plugin.SeriesShape
import io.rebble.libpebblecommon.plugin.ShortTextShape
import io.rebble.libpebblecommon.plugin.SourceDeclaration
import io.rebble.libpebblecommon.plugin.SourceEnvelope
import io.rebble.libpebblecommon.plugin.SourceInstance
import io.rebble.libpebblecommon.plugin.SourceShapeNames
import io.rebble.libpebblecommon.plugin.TextSeries
import io.rebble.libpebblecommon.plugin.TimestampSeries
import io.rebble.libpebblecommon.plugin.TimestampShape
import io.rebble.libpebblecommon.weather.WeatherDailyForecast
import io.rebble.libpebblecommon.weather.WeatherType
import kotlin.math.roundToInt
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.encodeToJsonElement

/**
 * The two plugins watchfaces such as Gridlock expect the phone app to provide, which live in the
 * Core Devices app rather than in libpebble3. Same uuids, categories and property names as theirs,
 * so a face cannot tell them apart; Agate's versions serve current conditions and hourly and daily
 * series (no drawn icons) and fixed complication slots.
 */
fun registerAgatePlugins(lib: LibPebble, fahrenheit: Flow<Boolean>) {
    lib.registerPlugin(PreferencesPlugin(lib, fahrenheit))
    lib.registerPlugin(WeatherPlugin(lib, fahrenheit))
}

/** Units, the readings shown in complication slots, and the weather locations. */
class PreferencesPlugin(private val lib: LibPebble, private val fahrenheit: Flow<Boolean>) : NativePlugin {
    override val pluginUuid: Uuid = UUID
    override val name = "Preferences"
    override val description = "The user's units and locale, the readings they want in complication slots, and their weather locations."

    override val sources = listOf(
        SourceDeclaration(CATEGORY, listOf(ITEM_UNITS), UNIT_PROPERTIES.associateWith { listOf(SourceShapeNames.SHORT_TEXT) }),
        SourceDeclaration(
            CATEGORY, listOf(ITEM_COMPLICATIONS),
            mapOf(
                "category" to listOf(SourceShapeNames.SHORT_TEXT),
                "item" to listOf(SourceShapeNames.SHORT_TEXT),
                "index" to listOf(SourceShapeNames.NUMERIC_VALUE),
                "property" to listOf(SourceShapeNames.SHORT_TEXT),
            ),
            supportsMultiple = true,
        ),
        SourceDeclaration(
            CATEGORY, listOf(ITEM_WEATHER_LOCATION),
            mapOf(
                SourceInstance.PROPERTY_NAME to listOf(SourceShapeNames.SHORT_TEXT),
                "latitude" to listOf(SourceShapeNames.NUMERIC_VALUE),
                "longitude" to listOf(SourceShapeNames.NUMERIC_VALUE),
                "current" to listOf(SourceShapeNames.BOOLEAN),
            ),
            supportsMultiple = true,
            callerPermissions = listOf(PluginPermission(PluginPermissions.LOCATION)),
        ),
    )

    override fun observe(category: String, item: String, properties: List<String>?, iconPixelSize: IconPixelSize?, limit: Int?): Flow<SourceEnvelope> {
        if (!serves(category, item)) return emptyFlow()
        return when (item) {
            ITEM_UNITS -> combine(lib.healthSettings, lib.watchPrefs, lib.watches, fahrenheit) { health, prefs, watches, f ->
                val clock24h = prefs.firstOrNull { it.pref == BoolWatchPref.Clock24h }?.valueOrDefault() as? Boolean ?: false
                val language = watches.filterIsInstance<ConnectedWatchInfo>().firstOrNull()?.watchInfo?.language
                val locale = language?.takeIf { it.isNotBlank() }?.replace('_', '-') ?: Locale.current.toLanguageTag()
                envelope(listOf(SourceInstance("units", units(health.imperialUnits, f, clock24h, locale).mapValues { text(it.value) })))
            }
            ITEM_COMPLICATIONS -> flowOf(envelope(DEFAULT_COMPLICATIONS.mapIndexed { i, slot -> SourceInstance(i.toString(), slot.properties()) }))
            else -> lib.currentWeather.map { entries -> envelope(entries.map { it.locationInstance() }) }
        }
    }

    private fun envelope(instances: List<SourceInstance>) = SourceEnvelope(pluginUuid.toString(), null, instances)

    private fun WeatherAppEntry.locationInstance() = SourceInstance(
        key.toString(),
        buildMap {
            put(SourceInstance.PROPERTY_NAME, text(locationName))
            latitude?.let { put("latitude", number(NumericValueShape(it))) }
            longitude?.let { put("longitude", number(NumericValueShape(it))) }
            put("current", mapOf(SourceShapeNames.BOOLEAN to encode(BooleanShape(isCurrentLocation))))
        },
    )

    /** One complication slot: instance [index] of `category/item`, showing [property]. */
    data class Slot(val category: String, val item: String, val index: Int, val property: String) {
        fun properties() = mapOf(
            "category" to text(category),
            "item" to text(item),
            "index" to number(NumericValueShape(index.toDouble())),
            "property" to text(property),
        )
    }

    companion object {
        val UUID: Uuid = Uuid.parse("00000000-0000-0000-0001-000000000009")
        const val CATEGORY = "preferences"
        const val ITEM_UNITS = "units"
        const val ITEM_COMPLICATIONS = "complications"
        const val ITEM_WEATHER_LOCATION = "weather_location"
        private val UNIT_PROPERTIES = listOf("locale", "temperature", "distance", "wind_speed", "pressure", "precipitation", "clock")

        /** The Core Devices app's defaults; Agate has no screen to change them yet. */
        val DEFAULT_COMPLICATIONS = listOf(
            Slot("weather", "location", 0, "temperature"),
            Slot("phone", "phone_state", 0, "battery_level"),
            Slot("calendar", "event", 0, "starts_at"),
            Slot("weather", "location", 0, "condition"),
        )

        fun units(imperial: Boolean, fahrenheit: Boolean, clock24h: Boolean, locale: String): Map<String, String> = mapOf(
            "locale" to locale,
            "temperature" to if (fahrenheit) "°F" else "°C",
            "distance" to if (imperial) "mi" else "km",
            "wind_speed" to if (imperial) "mph" else "km/h",
            "pressure" to if (imperial) "inHg" else "hPa",
            "precipitation" to if (imperial) "in" else "mm",
            "clock" to if (clock24h) "24h" else "12h",
        )
    }
}

/** Current conditions and the days ahead for each place in the forecast Agate sends to the watch's Weather app. */
class WeatherPlugin(private val lib: LibPebble, private val fahrenheit: Flow<Boolean>) : NativePlugin {
    override val pluginUuid: Uuid = UUID
    override val name = "Weather"
    override val description = "Current conditions and forecast for the user's weather locations."

    override val sources = listOf(
        SourceDeclaration(
            CATEGORY, listOf(ITEM_LOCATION),
            mapOf(
                SourceInstance.PROPERTY_NAME to listOf(SourceShapeNames.SHORT_TEXT),
                "temperature" to TEMPERATURE,
                "feels_like" to TEMPERATURE,
                "high" to TEMPERATURE,
                "low" to TEMPERATURE,
                "condition" to listOf(SourceShapeNames.SHORT_TEXT, SourceShapeNames.LONG_TEXT),
                "condition_code" to listOf(SourceShapeNames.LONG_TEXT),
                "precipitation" to listOf(SourceShapeNames.NUMERIC_VALUE, SourceShapeNames.SHORT_TEXT),
                "wind_speed" to listOf(SourceShapeNames.NUMERIC_VALUE, SourceShapeNames.SHORT_TEXT),
                "wind_direction" to listOf(SourceShapeNames.NUMERIC_VALUE),
                "humidity" to listOf(SourceShapeNames.NUMERIC_VALUE, SourceShapeNames.SHORT_TEXT),
                "utc_offset" to listOf(SourceShapeNames.NUMERIC_VALUE),
                "sunrise" to listOf(SourceShapeNames.TIMESTAMP),
                "sunset" to listOf(SourceShapeNames.TIMESTAMP),
                "hourly_temperature" to NUMERIC_SERIES,
                "hourly_condition" to listOf(SourceShapeNames.series(SourceShapeNames.SHORT_TEXT)),
                "hourly_condition_code" to listOf(SourceShapeNames.series(SourceShapeNames.LONG_TEXT)),
                "hourly_precipitation" to NUMERIC_SERIES,
                "hourly_precipitation_amount" to NUMERIC_SERIES,
                "daily_high" to NUMERIC_SERIES,
                "daily_low" to NUMERIC_SERIES,
                "daily_condition" to listOf(SourceShapeNames.series(SourceShapeNames.SHORT_TEXT)),
                "daily_condition_code" to listOf(SourceShapeNames.series(SourceShapeNames.LONG_TEXT)),
                "daily_precipitation" to NUMERIC_SERIES,
                "daily_sunrise" to listOf(SourceShapeNames.series(SourceShapeNames.TIMESTAMP)),
                "daily_sunset" to listOf(SourceShapeNames.series(SourceShapeNames.TIMESTAMP)),
            ),
            supportsMultiple = true,
            callerPermissions = listOf(PluginPermission(PluginPermissions.LOCATION)),
            suggestedRefreshIntervalSec = 900,
        ),
    )

    override fun observe(category: String, item: String, properties: List<String>?, iconPixelSize: IconPixelSize?, limit: Int?): Flow<SourceEnvelope> {
        if (!serves(category, item)) return emptyFlow()
        return combine(lib.currentWeather, fahrenheit, lib.healthSettings) { entries, f, health ->
            SourceEnvelope(pluginUuid.toString(), null, entries.map { instance(it, if (f) "°F" else "°C", health.imperialUnits) })
        }
    }

    companion object {
        val UUID: Uuid = Uuid.parse("00000000-0000-0000-0001-000000000002")
        const val CATEGORY = "weather"
        const val ITEM_LOCATION = "location"
        private val TEMPERATURE = listOf(SourceShapeNames.SHORT_TEXT, SourceShapeNames.LONG_TEXT, SourceShapeNames.NUMERIC_VALUE)
        private val NUMERIC_SERIES = listOf(SourceShapeNames.NUMERIC_VALUE, SourceShapeNames.SHORT_TEXT).map(SourceShapeNames::series)
        private const val SECONDS_PER_DAY = 86_400L
        private const val SECONDS_PER_HOUR = 3600L

        /** Temperatures in [entry] are already in the user's unit; wind arrives in mph. */
        fun instance(entry: WeatherAppEntry, unit: String, imperial: Boolean) = SourceInstance(
            entry.key.toString(),
            buildMap {
                put(SourceInstance.PROPERTY_NAME, text(entry.locationName))
                put("temperature", temperature(entry.currentTemp, unit))
                put("feels_like", temperature(entry.todayFeelsLikeTemp ?: entry.currentTemp, unit))
                put("high", temperature(entry.todayHighTemp, unit))
                put("low", temperature(entry.todayLowTemp, unit))
                put("condition", mapOf(
                    SourceShapeNames.SHORT_TEXT to encode(ShortTextShape(conditionName(entry.currentWeatherType))),
                    SourceShapeNames.LONG_TEXT to encode(LongTextShape(entry.forecastShort)),
                ))
                put("condition_code", mapOf(SourceShapeNames.LONG_TEXT to encode(LongTextShape(conditionCode(entry.currentWeatherType)))))
                entry.todayPrecipProbability?.let { put("precipitation", percent(it.toDouble())) }
                entry.todayWindSpeed?.let { mph ->
                    val (speed, label) = if (imperial) mph.toDouble() to "mph" else mph * 1.609344 to "km/h"
                    put("wind_speed", mapOf(
                        SourceShapeNames.NUMERIC_VALUE to encode(NumericValueShape(mph.toDouble(), "mph")),
                        SourceShapeNames.SHORT_TEXT to encode(ShortTextShape("${speed.roundToInt()} $label")),
                    ))
                }
                entry.todayWindDirection?.let { put("wind_direction", number(NumericValueShape(it.toDouble(), "°", 0.0, 360.0))) }
                val today = entry.dailyForecast?.firstOrNull()
                today?.humidityPct?.let { put("humidity", percent(it.toDouble())) }
                entry.locationUtcOffsetMin?.let { put("utc_offset", number(NumericValueShape(it.toDouble(), "min"))) }
                today?.sunriseUtcSecs?.let { put("sunrise", mapOf(SourceShapeNames.TIMESTAMP to encode(TimestampShape(it)))) }
                today?.sunsetUtcSecs?.let { put("sunset", mapOf(SourceShapeNames.TIMESTAMP to encode(TimestampShape(it)))) }
                putAll(hourlySeries(entry, unit))
                putAll(dailySeries(entry, unit))
            },
        )

        /** Core's `hourly_*` series: today's and tomorrow's hours from local midnight, so index 24 is tomorrow at midnight. */
        private fun hourlySeries(entry: WeatherAppEntry, unit: String) = buildMap {
            val hours = entry.todayHourly.orEmpty() + entry.tomorrowHourly.orEmpty()
            if (hours.isEmpty()) return@buildMap
            val start = forecastDayStart(entry)
            fun series(property: String, build: SeriesShape.() -> SeriesShape) =
                put(property, mapOf(SourceShapeNames.SERIES to encode(SeriesShape(start, SECONDS_PER_HOUR).build())))
            series("hourly_temperature") { temperatures(hours.map { it.temp.toShort() }, unit) }
            series("hourly_condition") { copy(shortText = TextSeries(hours.map { conditionName(it.weatherType.code) })) }
            series("hourly_condition_code") { copy(longText = TextSeries(hours.map { conditionCode(it.weatherType.code) })) }
            if (hours.any { it.precipProbability != null }) {
                series("hourly_precipitation") { percents(hours.map { it.precipProbability?.toDouble() }) }
            }
            if (hours.any { it.precipMm != null }) {
                series("hourly_precipitation_amount") {
                    val mm = hours.map { it.precipMm }
                    copy(
                        numericValue = NumericSeries(mm, unit = "mm", min = 0.0),
                        shortText = TextSeries(mm.map { it?.let { amount -> "${(amount * 10).roundToInt() / 10.0} mm" } }),
                    )
                }
            }
        }

        /**
         * Core's `daily_*` series: one value per day from local midnight on the day of the forecast,
         * so index 1 is tomorrow. A face written for Core reads the same names here.
         */
        private fun dailySeries(entry: WeatherAppEntry, unit: String) = buildMap {
            val days = entry.dailyForecast.orEmpty()
            if (days.isEmpty()) return@buildMap
            val start = forecastDayStart(entry)
            fun series(property: String, build: SeriesShape.() -> SeriesShape) =
                put(property, mapOf(SourceShapeNames.SERIES to encode(SeriesShape(start, SECONDS_PER_DAY).build())))
            fun times(property: String, pick: (WeatherDailyForecast) -> Long?) {
                if (days.any { pick(it) != null }) series(property) { copy(timestamp = TimestampSeries(days.map(pick))) }
            }
            series("daily_high") { temperatures(days.map { it.highTemp }, unit) }
            series("daily_low") { temperatures(days.map { it.lowTemp }, unit) }
            series("daily_condition") { copy(shortText = TextSeries(days.map { conditionName(it.weatherType.code) })) }
            series("daily_condition_code") { copy(longText = TextSeries(days.map { conditionCode(it.weatherType.code) })) }
            series("daily_precipitation") { percents(days.map { it.precipProbability?.toDouble() }) }
            times("daily_sunrise") { it.sunriseUtcSecs }
            times("daily_sunset") { it.sunsetUtcSecs }
        }

        private fun SeriesShape.percents(values: List<Double?>) = copy(
            numericValue = NumericSeries(values, unit = "%", min = 0.0, max = 100.0),
            shortText = TextSeries(values.map { it?.let { percent -> "${percent.roundToInt()}%" } }),
        )

        private fun SeriesShape.temperatures(temps: List<Short>, unit: String) = copy(
            numericValue = NumericSeries(temps.map { it.toDouble() }, unit = unit),
            shortText = TextSeries(temps.map { "$it$unit" }),
        )

        /** Local midnight, in epoch seconds, on the day the forecast was fetched; the place's offset, else UTC. */
        fun forecastDayStart(entry: WeatherAppEntry): Long {
            val offset = (entry.locationUtcOffsetMin ?: 0) * 60L
            val local = entry.lastUpdateTimeUtcSecs + offset
            return local - local.mod(SECONDS_PER_DAY) - offset
        }

        private fun temperature(value: Short, unit: String) = mapOf(
            SourceShapeNames.SHORT_TEXT to encode(ShortTextShape("$value$unit")),
            SourceShapeNames.LONG_TEXT to encode(LongTextShape("$value$unit")),
            SourceShapeNames.NUMERIC_VALUE to encode(NumericValueShape(value.toDouble(), unit)),
        )

        private fun percent(value: Double) = mapOf(
            SourceShapeNames.NUMERIC_VALUE to encode(NumericValueShape(value, "%", 0.0, 100.0)),
            SourceShapeNames.SHORT_TEXT to encode(ShortTextShape("${value.roundToInt()}%")),
        )

        private fun weatherType(code: Byte) = WeatherType.entries.firstOrNull { it.code == code }

        fun conditionName(code: Byte) = when (weatherType(code)) {
            WeatherType.PartlyCloudy -> "Partly cloudy"
            WeatherType.CloudyDay -> "Cloudy"
            WeatherType.LightSnow -> "Light snow"
            WeatherType.LightRain -> "Light rain"
            WeatherType.HeavyRain -> "Heavy rain"
            WeatherType.HeavySnow -> "Heavy snow"
            WeatherType.Sun -> "Sunny"
            WeatherType.RainAndSnow -> "Rain and snow"
            else -> "Unknown"
        }

        /** The fixed vocabulary from the plugin API docs, for faces that draw their own artwork. */
        fun conditionCode(code: Byte) = when (weatherType(code)) {
            WeatherType.PartlyCloudy -> "partly_cloudy"
            WeatherType.CloudyDay -> "cloudy"
            WeatherType.LightSnow -> "light_snow"
            WeatherType.LightRain -> "light_rain"
            WeatherType.HeavyRain -> "heavy_rain"
            WeatherType.HeavySnow -> "heavy_snow"
            WeatherType.Sun -> "sun"
            WeatherType.RainAndSnow -> "rain_and_snow"
            else -> "unknown"
        }
    }
}

private fun text(value: String) = mapOf(SourceShapeNames.SHORT_TEXT to encode(ShortTextShape(value)))

private fun number(value: NumericValueShape) = mapOf(SourceShapeNames.NUMERIC_VALUE to encode(value))

private inline fun <reified T> encode(value: T): JsonElement = Json.encodeToJsonElement(value)

package com.lazydevs.agate.health

import com.lazydevs.agate.core.AgateConnection
import com.lazydevs.agate.core.WatchLink
import io.rebble.libpebblecommon.connection.HealthApi
import io.rebble.libpebblecommon.connection.HealthDataApi
import io.rebble.libpebblecommon.database.entity.HRMonitoringInterval
import io.rebble.libpebblecommon.database.entity.HealthGender
import io.rebble.libpebblecommon.health.HealthSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.time.Duration.Companion.minutes

class LibPebbleHealthRepository(
    private val health: HealthApi,
    private val data: HealthDataApi,
    private val connection: AgateConnection,
    private val zone: () -> TimeZone = { TimeZone.currentSystemDefault() },
    private val today: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
) : HealthRepository {

    private var lastSettings: HealthSettings? = null

    override val profile: Flow<HealthProfile?> = health.healthSettings.map { settings ->
        lastSettings = settings
        settings.toProfile()
    }

    override val connected: Flow<Boolean> =
        connection.watches.map { list -> list.any { it.link == WatchLink.Connected } }.distinctUntilChanged()

    override val summary: Flow<HealthSummary> =
        merge(flowOf(Unit), health.healthDataUpdated).map { compute() }

    override suspend fun updateProfile(profile: HealthProfile) {
        val base = lastSettings ?: health.healthSettings.first()
        health.updateHealthSettings(
            base.copy(
                trackingEnabled = profile.trackingEnabled,
                heightMm = profile.heightMm.coerceIn(500, 2800).toShort(),
                weightDag = profile.weightDag.coerceIn(1000, 50000).toShort(),
                // libpebble3 keeps the birth year and derives the age from it each year; setting only
                // ageYears would be recomputed back from the old birth year.
                ageYears = profile.ageYears.coerceIn(1, 120),
                birthYear = Clock.System.todayIn(zone()).year - profile.ageYears.coerceIn(1, 120),
                gender = when (profile.gender) {
                    GenderOption.Female -> HealthGender.Female
                    GenderOption.Male -> HealthGender.Male
                    GenderOption.Other -> HealthGender.Other
                },
                imperialUnits = profile.imperial,
                hrmEnabled = profile.heartRateInterval != HeartRateInterval.Off,
                hrmMeasurementInterval = when (profile.heartRateInterval) {
                    HeartRateInterval.FiveMinutes -> HRMonitoringInterval.FiveMin
                    HeartRateInterval.TenMinutes -> HRMonitoringInterval.TenMin
                    HeartRateInterval.ThirtyMinutes -> HRMonitoringInterval.ThirtyMin
                    HeartRateInterval.Hourly -> HRMonitoringInterval.OneHour
                    HeartRateInterval.Off -> HRMonitoringInterval.Disabled
                },
                activityInsightsEnabled = profile.activityInsights,
                sleepInsightsEnabled = profile.sleepInsights,
            ),
        )
    }

    override suspend fun sync() {
        health.requestHealthData(fullSync = false)
    }

    override suspend fun report(range: HealthRange, offset: Int): RangeReport {
        val zone = zone()
        val today = today()
        val (first, last) = when (range) {
            HealthRange.Day -> today.minus(offset, DateTimeUnit.DAY).let { it to it }
            HealthRange.Week -> today.minus(offset * 7, DateTimeUnit.DAY).let { d -> d.minus(d.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY) }.let { it to it.plus(6, DateTimeUnit.DAY) }
            HealthRange.Month -> LocalDate(today.year, today.month, 1).minus(offset, DateTimeUnit.MONTH).let { it to it.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY) }
        }
        val startOf = { d: LocalDate -> d.atStartOfDayIn(zone).epochSeconds }
        val dayList = generateSequence(first) { it.plus(1, DateTimeUnit.DAY) }.takeWhile { it <= last }.toList()
        val byDay = data.getDailyAggregates(startOf(first), startOf(last.plus(1, DateTimeUnit.DAY))).associateBy { it.day }
        val days = dayList.map { day ->
            val agg = byDay[day.toString()]
            DayActivity(
                day = day.toString(),
                steps = agg?.steps ?: 0,
                distanceCm = agg?.distanceCm ?: 0,
                activeMinutes = agg?.activeMinutes ?: 0,
                kcal = ((agg?.activeGramCalories ?: 0) + (agg?.restingGramCalories ?: 0)) / 1000,
            )
        }
        // Only days up to today can have slept or measured anything.
        val pastDays = dayList.filter { it <= today }
        val sleep = pastDays.mapNotNull { day ->
            data.getDailySleepSession(startOf(day))?.takeIf { it.totalSleep > 0 }?.let {
                DaySleep(day.toString(), it.totalSleep, it.deepSleep, it.firstStart, it.lastEnd)
            }
        }
        val typicalByWeekday = (0..6).associateWith { dow -> data.getTypicalSteps(dow).sum() }
        val typical = when (range) {
            HealthRange.Day -> typicalByWeekday[first.dayOfWeek.isoDayNumber - 1]
            else -> typicalByWeekday.values.filter { it > 0 }.takeIf { it.isNotEmpty() }?.average()?.toLong()
        }?.takeIf { it > 0 }
        val resting = pastDays.takeLast(31).mapNotNull { data.getRestingHeartRate(startOf(it)) }
        // The Day view draws the day itself, so it reads the per-minute records.
        val dayMinutes = if (range == HealthRange.Day) data.getHealthDataForRange(startOf(first), startOf(first.plus(1, DateTimeUnit.DAY))) else emptyList()
        val night = if (range == HealthRange.Day) data.getDailySleepSession(startOf(first)) else null
        return RangeReport(
            range = range, offset = offset, startDay = first.toString(), endDay = last.toString(),
            days = days,
            typicalStepsPerDay = typical,
            sleep = sleep,
            typicalSleepSeconds = data.getTypicalSleepSeconds().takeIf { it > 0 },
            averageBedtimeSec = sleep.map { secondsOfDay(it.startEpochSec, zone, afterNoonIsNegative = true) }.average().takeIf { sleep.isNotEmpty() }?.toInt()?.let { if (it < 0) it + 86400 else it },
            averageWakeSec = sleep.map { secondsOfDay(it.endEpochSec, zone, afterNoonIsNegative = false) }.average().takeIf { sleep.isNotEmpty() }?.toInt(),
            averageBpm = data.getAverageHeartRate(startOf(first), startOf(last.plus(1, DateTimeUnit.DAY)))?.let { kotlin.math.round(it).toInt() },
            restingBpm = resting.takeIf { it.isNotEmpty() }?.average()?.let { kotlin.math.round(it).toInt() },
            zoneMinutes = data.getHRZoneMinutes(startOf(first), startOf(last.plus(1, DateTimeUnit.DAY))),
            latest = if (range == HealthRange.Day && offset == 0) data.getLatestHeartRateReading()?.let {
                HeartRateSummary(it.bpm, it.timestampEpochSec, data.getRestingHeartRate(startOf(today)))
            } else null,
            hourlySteps = if (range == HealthRange.Day) hourlySteps(dayMinutes.map { it.timestamp to it.steps }, startOf(first)) else emptyList(),
            heartRate = heartPoints(dayMinutes.map { it.timestamp to it.heartRate }, startOf(first)),
            sleepStretches = night?.intervals.orEmpty().map { SleepStretch(it.start, it.end, it.isDeep, it.isNap) }.sortedBy { it.startEpochSec },
        )
    }

    /** Seconds past local midnight; bedtimes after noon count as negative so 23:30 and 00:30 average to midnight. */
    private fun secondsOfDay(epochSec: Long, zone: TimeZone, afterNoonIsNegative: Boolean): Int {
        val t = Instant.fromEpochSeconds(epochSec).toLocalDateTime(zone).time.toSecondOfDay()
        return if (afterNoonIsNegative && t >= 12 * 3600) t - 86400 else t
    }

    override fun start(scope: CoroutineScope) {
        scope.launch {
            connected.collect { isConnected ->
                if (!isConnected) return@collect
                // Give the connection a moment to finish its handshake, then pull what the watch
                // recorded while apart; keep pulling while it stays connected.
                delay(15_000)
                while (true) {
                    sync()
                    delay(SYNC_PERIOD.inWholeMilliseconds)
                }
            }
        }
    }

    private suspend fun compute(): HealthSummary {
        val zone = zone()
        val today = today()
        val startOf = { d: LocalDate -> d.atStartOfDayIn(zone).epochSeconds }
        val todayStart = startOf(today)
        val tomorrowStart = startOf(today.plus(1, DateTimeUnit.DAY))
        val weekStart = startOf(today.minus(6, DateTimeUnit.DAY))

        val latest = data.getLatestTimestamp()?.takeIf { it > 0 }
        val byDay = data.getDailyAggregates(weekStart, tomorrowStart).associateBy { it.day }
        val week = (6 downTo 0).map { back ->
            val day = today.minus(back, DateTimeUnit.DAY)
            val agg = byDay[day.toString()]
            DayActivity(
                day = day.toString(),
                steps = agg?.steps ?: 0,
                distanceCm = agg?.distanceCm ?: 0,
                activeMinutes = agg?.activeMinutes ?: 0,
                kcal = ((agg?.activeGramCalories ?: 0) + (agg?.restingGramCalories ?: 0)) / 1000,
            )
        }
        val sleep = data.getDailySleepSession(todayStart)?.let {
            SleepSummary(totalSeconds = it.totalSleep, deepSeconds = it.deepSleep, startEpochSec = it.firstStart, endEpochSec = it.lastEnd)
        }
        val heart = data.getLatestHeartRateReading()?.let {
            HeartRateSummary(bpm = it.bpm, atEpochSec = it.timestampEpochSec, restingBpm = data.getRestingHeartRate(todayStart))
        }
        return HealthSummary(
            today = week.lastOrNull(),
            week = week,
            sleep = sleep,
            heartRate = heart,
            lastDataEpochSec = latest,
        )
    }

    private companion object {
        val SYNC_PERIOD = 30.minutes
    }
}

private fun HealthSettings.toProfile() = HealthProfile(
    trackingEnabled = trackingEnabled,
    heightMm = heightMm.toInt(),
    weightDag = weightDag.toInt(),
    ageYears = ageYears,
    gender = when (gender) {
        HealthGender.Female -> GenderOption.Female
        HealthGender.Male -> GenderOption.Male
        HealthGender.Other -> GenderOption.Other
    },
    imperial = imperialUnits,
    heartRateInterval = if (!hrmEnabled) HeartRateInterval.Off else when (hrmMeasurementInterval) {
        HRMonitoringInterval.FiveMin -> HeartRateInterval.FiveMinutes
        HRMonitoringInterval.TenMin -> HeartRateInterval.TenMinutes
        HRMonitoringInterval.ThirtyMin -> HeartRateInterval.ThirtyMinutes
        HRMonitoringInterval.OneHour -> HeartRateInterval.Hourly
        HRMonitoringInterval.Disabled -> HeartRateInterval.Off
    },
    activityInsights = activityInsightsEnabled,
    sleepInsights = sleepInsightsEnabled,
)

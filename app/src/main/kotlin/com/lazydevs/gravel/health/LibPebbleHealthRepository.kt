package com.lazydevs.gravel.health

import com.lazydevs.gravel.core.GravelConnection
import com.lazydevs.gravel.core.WatchLink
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
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Duration.Companion.minutes

class LibPebbleHealthRepository(
    private val health: HealthApi,
    private val data: HealthDataApi,
    private val connection: GravelConnection,
    private val zone: () -> ZoneId = { ZoneId.systemDefault() },
    private val today: () -> LocalDate = { LocalDate.now() },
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
                birthYear = java.time.Year.now(zone()).value - profile.ageYears.coerceIn(1, 120),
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
            HealthRange.Day -> today.minusDays(offset.toLong()).let { it to it }
            HealthRange.Week -> today.minusWeeks(offset.toLong()).with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)).let { it to it.plusDays(6) }
            HealthRange.Month -> java.time.YearMonth.from(today).minusMonths(offset.toLong()).let { it.atDay(1) to it.atEndOfMonth() }
        }
        val startOf = { d: LocalDate -> d.atStartOfDay(zone).toEpochSecond() }
        val dayList = generateSequence(first) { it.plusDays(1) }.takeWhile { !it.isAfter(last) }.toList()
        val byDay = data.getDailyAggregates(startOf(first), startOf(last.plusDays(1))).associateBy { it.day }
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
        val pastDays = dayList.filter { !it.isAfter(today) }
        val sleep = pastDays.mapNotNull { day ->
            data.getDailySleepSession(startOf(day))?.takeIf { it.totalSleep > 0 }?.let {
                DaySleep(day.toString(), it.totalSleep, it.deepSleep, it.firstStart, it.lastEnd)
            }
        }
        val typicalByWeekday = (0..6).associateWith { dow -> data.getTypicalSteps(dow).sum() }
        val typical = when (range) {
            HealthRange.Day -> typicalByWeekday[first.dayOfWeek.value - 1]
            else -> typicalByWeekday.values.filter { it > 0 }.takeIf { it.isNotEmpty() }?.average()?.toLong()
        }?.takeIf { it > 0 }
        val resting = pastDays.takeLast(31).mapNotNull { data.getRestingHeartRate(startOf(it)) }
        return RangeReport(
            range = range, offset = offset, startDay = first.toString(), endDay = last.toString(),
            days = days,
            typicalStepsPerDay = typical,
            sleep = sleep,
            typicalSleepSeconds = data.getTypicalSleepSeconds().takeIf { it > 0 },
            averageBedtimeSec = sleep.map { secondsOfDay(it.startEpochSec, zone, afterNoonIsNegative = true) }.average().takeIf { sleep.isNotEmpty() }?.toInt()?.let { if (it < 0) it + 86400 else it },
            averageWakeSec = sleep.map { secondsOfDay(it.endEpochSec, zone, afterNoonIsNegative = false) }.average().takeIf { sleep.isNotEmpty() }?.toInt(),
            averageBpm = data.getAverageHeartRate(startOf(first), startOf(last.plusDays(1)))?.let { kotlin.math.round(it).toInt() },
            restingBpm = resting.takeIf { it.isNotEmpty() }?.average()?.let { kotlin.math.round(it).toInt() },
            zoneMinutes = data.getHRZoneMinutes(startOf(first), startOf(last.plusDays(1))),
            latest = if (range == HealthRange.Day && offset == 0) data.getLatestHeartRateReading()?.let {
                HeartRateSummary(it.bpm, it.timestampEpochSec, data.getRestingHeartRate(startOf(today)))
            } else null,
        )
    }

    /** Seconds past local midnight; bedtimes after noon count as negative so 23:30 and 00:30 average to midnight. */
    private fun secondsOfDay(epochSec: Long, zone: ZoneId, afterNoonIsNegative: Boolean): Int {
        val t = java.time.Instant.ofEpochSecond(epochSec).atZone(zone).toLocalTime().toSecondOfDay()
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
        val startOf = { d: LocalDate -> d.atStartOfDay(zone).toEpochSecond() }
        val todayStart = startOf(today)
        val tomorrowStart = startOf(today.plusDays(1))
        val weekStart = startOf(today.minusDays(6))

        val latest = data.getLatestTimestamp()?.takeIf { it > 0 }
        val byDay = data.getDailyAggregates(weekStart, tomorrowStart).associateBy { it.day }
        val week = (6 downTo 0).map { back ->
            val day = today.minusDays(back.toLong())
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

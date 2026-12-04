package com.lazydevs.gravel.health

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow

enum class GenderOption { Female, Male, Other }

/** How often the watch samples heart rate in the background. */
enum class HeartRateInterval { FiveMinutes, TenMinutes, ThirtyMinutes, Hourly, Off }

/** The user's health profile as stored on the watch (height, weight and so on drive its estimates). */
data class HealthProfile(
    val trackingEnabled: Boolean = true,
    val heightMm: Int = 1700,
    val weightDag: Int = 7000,
    val ageYears: Int = 30,
    val gender: GenderOption = GenderOption.Other,
    val imperial: Boolean = false,
    val heartRateInterval: HeartRateInterval = HeartRateInterval.TenMinutes,
    val activityInsights: Boolean = true,
    val sleepInsights: Boolean = true,
)

/** One local day's movement totals; [day] is an ISO date (yyyy-MM-dd). */
data class DayActivity(
    val day: String,
    val steps: Long = 0,
    val distanceCm: Long = 0,
    val activeMinutes: Long = 0,
    val kcal: Long = 0,
)

data class SleepSummary(val totalSeconds: Long, val deepSeconds: Long, val startEpochSec: Long, val endEpochSec: Long)

data class HeartRateSummary(val bpm: Int, val atEpochSec: Long, val restingBpm: Int?)

enum class HealthRange { Day, Week, Month }

data class DaySleep(val day: String, val totalSeconds: Long, val deepSeconds: Long, val startEpochSec: Long, val endEpochSec: Long)

/**
 * One period of history: a calendar day, a Monday-to-Sunday week, or a calendar month.
 * [offset] 0 is the current period, 1 the one before, and so on. Days with no data are present
 * with zeros so charts keep their shape; averages count only days that have data.
 */
data class RangeReport(
    val range: HealthRange,
    val offset: Int,
    /** ISO dates, inclusive. */
    val startDay: String,
    val endDay: String,
    val days: List<DayActivity> = emptyList(),
    /** Steps the watch's history says are usual for a day like these; null without history. */
    val typicalStepsPerDay: Long? = null,
    val sleep: List<DaySleep> = emptyList(),
    val typicalSleepSeconds: Long? = null,
    /** Mean bedtime and wake time as seconds past midnight local time; bedtime may exceed 86400 for after-midnight means. */
    val averageBedtimeSec: Int? = null,
    val averageWakeSec: Int? = null,
    val averageBpm: Int? = null,
    val restingBpm: Int? = null,
    /** Minutes per heart-rate zone: 0 rest, 1 light, 2 cardio, 3 high. */
    val zoneMinutes: Map<Int, Long> = emptyMap(),
    /** Only for today. */
    val latest: HeartRateSummary? = null,
) {
    val steps: Long get() = days.sumOf { it.steps }
    val distanceCm: Long get() = days.sumOf { it.distanceCm }
    val activeMinutes: Long get() = days.sumOf { it.activeMinutes }
    val kcal: Long get() = days.sumOf { it.kcal }
    val daysWithData: Int get() = days.count { it.steps > 0 }
    val averageSteps: Long get() = if (daysWithData == 0) 0 else steps / daysWithData
    val nightsWithSleep: Int get() = sleep.count { it.totalSeconds > 0 }
    val averageSleepSeconds: Long get() = if (nightsWithSleep == 0) 0 else sleep.sumOf { it.totalSeconds } / nightsWithSleep
    val averageDeepSeconds: Long get() = if (nightsWithSleep == 0) 0 else sleep.sumOf { it.deepSeconds } / nightsWithSleep
    val hasData: Boolean get() = daysWithData > 0 || nightsWithSleep > 0 || averageBpm != null
}

data class HealthSummary(
    val today: DayActivity? = null,
    /** Seven days ending today, oldest first, with zero rows for days without data. */
    val week: List<DayActivity> = emptyList(),
    val sleep: SleepSummary? = null,
    val heartRate: HeartRateSummary? = null,
    /** Timestamp (epoch seconds) of the newest minute synced from the watch. */
    val lastDataEpochSec: Long? = null,
) {
    val hasData get() = lastDataEpochSec != null
}

/** Health data and settings, free of library types so the UI and tests never see libpebble3. */
interface HealthRepository {
    /** Null until the stored settings have loaded. */
    val profile: Flow<HealthProfile?>
    val summary: Flow<HealthSummary>
    val connected: Flow<Boolean>
    suspend fun updateProfile(profile: HealthProfile)
    /** Asks the connected watch to send whatever it has recorded since the last sync. */
    suspend fun sync()
    /** History for one period; cheap enough to call on every range change. */
    suspend fun report(range: HealthRange, offset: Int): RangeReport
    /** Syncs on every (re)connection and periodically while connected. */
    fun start(scope: CoroutineScope)
}

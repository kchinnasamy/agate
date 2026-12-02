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
    /** Syncs on every (re)connection and periodically while connected. */
    fun start(scope: CoroutineScope)
}

package com.lazydevs.agate.battery

import com.lazydevs.agate.core.heartbeat.Heartbeat
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** What the watch's hourly records say about its battery, worked out on the phone. */
data class BatterySummary(
    val latest: Latest?,
    /** The last day's records, oldest first. */
    val hours: List<Hour>,
    /** Charge used over the last day, not counting hours spent charging. */
    val dayUsedPct: Double,
    /** How long each power user was on over the last day, biggest first; zeros left out. */
    val usage: List<Usage>,
    /** Average drain per hour for each watchface with enough hours on its own, lowest first. */
    val watchfaces: List<FaceDrain>,
    /** The phone link over the last day; null when no record says. */
    val connection: Connection? = null,
) {
    /** [connected] out of the [bluetoothOn] time (not in airplane mode), and the link's real drops. */
    data class Connection(val connected: Duration, val bluetoothOn: Duration, val drops: Int)
    data class Latest(val time: Instant, val chargePct: Double?, val timeLeft: Duration?, val temperatureC: Double?)
    data class Hour(val time: Instant, val chargePct: Double?, val usedPct: Double, val charging: Boolean)
    data class Usage(val part: Part, val time: Duration)
    data class FaceDrain(val name: String, val uuid: String?, val hours: Int, val pctPerHour: Double)

    enum class Part(internal val key: String) {
        Backlight("backlight_on_time_ms"),
        Vibration("vibrator_on_time_ms"),
        Speaker("speaker_on_time_ms"),
        HeartRate("hrm_on_time_ms"),
        Display("display_flush_time_ms"),
        Calls("phone_call_time_ms"),
    }

    companion object {
        /** A watchface needs this many hours on screen before its average says much. */
        internal const val MIN_FACE_HOURS = 3

        fun of(heartbeats: List<Heartbeat>, now: Instant): BatterySummary {
            val day = heartbeats.filter { now - it.time <= 24.hours }
            val latest = heartbeats.maxByOrNull { it.time }?.let {
                Latest(
                    time = it.time,
                    chargePct = it.number("battery_soc_pct"),
                    timeLeft = it.number("battery_tte_s")?.takeIf { s -> s > 0 }?.seconds,
                    temperatureC = it.number("battery_temp_c")?.takeIf { c -> c != 0.0 },
                )
            }
            val hours = day.map { Hour(it.time, it.number("battery_soc_pct"), it.usedPct(), it.charging()) }
            val usage = Part.entries
                .map { part -> Usage(part, day.sumOf { it.number(part.key) ?: 0.0 }.milliseconds) }
                .filter { it.time > Duration.ZERO }
                .sortedByDescending { it.time }
            return BatterySummary(
                latest = latest,
                hours = hours,
                dayUsedPct = hours.filterNot { it.charging }.sumOf { it.usedPct },
                usage = usage,
                watchfaces = faceDrain(heartbeats),
                connection = connection(day),
            )
        }

        /** Only hours off the charger with one watchface on screen for most of the hour count. */
        private fun faceDrain(heartbeats: List<Heartbeat>): List<FaceDrain> =
            heartbeats
                .filter { !it.charging() && (it.number("watchface_time_ms") ?: 0.0) >= FACE_HOUR_MS }
                .groupBy { it.string("watchface_uuid") ?: it.string("watchface_name") }
                .mapNotNull { (key, hours) ->
                    if (key == null || hours.size < MIN_FACE_HOURS) return@mapNotNull null
                    val name = hours.last().string("watchface_name") ?: key
                    FaceDrain(name, hours.last().string("watchface_uuid"), hours.size, hours.sumOf { it.usedPct() } / hours.size)
                }
                .sortedBy { it.pctPerHour }

        private fun connection(day: List<Heartbeat>): Connection? {
            val bluetoothOn = day.sumOf { it.number("connectivity_expected_time_ms") ?: 0.0 }
            if (bluetoothOn <= 0.0) return null
            return Connection(
                connected = day.sumOf { it.number("connectivity_connected_time_ms") ?: 0.0 }.milliseconds,
                bluetoothOn = bluetoothOn.milliseconds,
                drops = day.sumOf { beat -> DROP_KEYS.sumOf { beat.number(it) ?: 0.0 } }.toInt(),
            )
        }

        /** Every reason the watch counts a link going down, from a timeout to the phone closing it. */
        private val DROP_KEYS = listOf(
            "ble_disconnect_conn_spvn_tmo_count",
            "ble_disconnect_rem_user_term_count",
            "ble_disconnect_conn_term_local_count",
            "ble_disconnect_lmp_ll_rsp_tmo_count",
            "ble_disconnect_conn_establishment_count",
            "ble_disconnect_other_count",
        )

        private fun Heartbeat.usedPct() = number("battery_soc_pct_drop") ?: 0.0
        private fun Heartbeat.charging() = (number("battery_charge_time_ms") ?: 0.0) > 0.0

        /** Three quarters of the hour. */
        private const val FACE_HOUR_MS = 45 * 60 * 1000.0
    }
}

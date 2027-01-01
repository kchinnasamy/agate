package com.lazydevs.agate.battery

import com.lazydevs.agate.core.heartbeat.Heartbeat
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class BatterySummaryTest {

    private val now = Instant.fromEpochSeconds(1_767_300_000L)

    private fun hour(
        hoursAgo: Int,
        charge: Double,
        used: Double,
        face: String? = "TicToc",
        faceMinutes: Int = 60,
        chargingMinutes: Int = 0,
        backlightMinutes: Int = 0,
    ) = Heartbeat(
        time = now - hoursAgo.hours,
        buildId = "",
        numbers = mapOf(
            "battery_soc_pct" to charge,
            "battery_soc_pct_drop" to used,
            "battery_charge_time_ms" to chargingMinutes.minutes.inWholeMilliseconds.toDouble(),
            "watchface_time_ms" to faceMinutes.minutes.inWholeMilliseconds.toDouble(),
            "backlight_on_time_ms" to backlightMinutes.minutes.inWholeMilliseconds.toDouble(),
            "battery_tte_s" to 36_000.0,
        ),
        strings = listOfNotNull(face?.let { "watchface_name" to it }, face?.let { "watchface_uuid" to "uuid-$it" }).toMap(),
    )

    @Test
    fun `the day's use leaves out hours on the charger`() {
        val summary = BatterySummary.of(
            listOf(
                hour(30, charge = 90.0, used = 5.0),
                hour(3, charge = 80.0, used = 1.0, backlightMinutes = 2),
                hour(2, charge = 95.0, used = 0.0, chargingMinutes = 40),
                hour(1, charge = 94.0, used = 1.5, backlightMinutes = 1),
            ),
            now,
        )
        assertEquals(3, summary.hours.size)
        assertEquals(2.5, summary.dayUsedPct)
        assertEquals(94.0, summary.latest?.chargePct)
        assertEquals(10.hours, summary.latest?.timeLeft)
        assertNull(summary.latest?.temperatureC, "0 means the watch has no temperature sensor")
        assertEquals(listOf(BatterySummary.Usage(BatterySummary.Part.Backlight, 3.minutes)), summary.usage)
    }

    @Test
    fun `a watchface needs enough off-charger hours mostly on screen to get an average`() {
        val hours = (1..4).map { hour(it, charge = 80.0, used = 1.0 + it % 2, face = "TicToc") } +
            (5..6).map { hour(it, charge = 80.0, used = 3.0, face = "Busy") } +
            hour(7, charge = 80.0, used = 9.0, face = "TicToc", faceMinutes = 20) +
            hour(8, charge = 80.0, used = 9.0, face = "TicToc", chargingMinutes = 10)
        val faces = BatterySummary.of(hours, now).watchfaces
        assertEquals(listOf(BatterySummary.FaceDrain("TicToc", "uuid-TicToc", 4, 1.5)), faces)
    }

    @Test
    fun `no records gives an empty summary`() {
        val summary = BatterySummary.of(emptyList(), now)
        assertNull(summary.latest)
        assertEquals(0.0, summary.dayUsedPct)
    }

    @Test
    fun `the connection line adds up the last day's connected time and drops`() {
        fun beat(hoursAgo: Int, connectedMinutes: Int, drops: Double) = Heartbeat(
            time = now - hoursAgo.hours, buildId = "",
            numbers = mapOf(
                "connectivity_expected_time_ms" to 60.minutes.inWholeMilliseconds.toDouble(),
                "connectivity_connected_time_ms" to connectedMinutes.minutes.inWholeMilliseconds.toDouble(),
                "ble_disconnect_conn_spvn_tmo_count" to drops,
                "ble_disconnect_other_count" to 1.0,
            ),
            strings = emptyMap(),
        )
        val connection = BatterySummary.of(listOf(beat(30, 0, 9.0), beat(2, 60, 0.0), beat(1, 45, 2.0)), now).connection
        assertEquals(BatterySummary.Connection(105.minutes, 120.minutes, drops = 4), connection)
    }

    @Test
    fun `no connection line without the fields`() {
        assertNull(BatterySummary.of(listOf(hour(1, charge = 50.0, used = 1.0)), now).connection)
    }
}

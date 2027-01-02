package com.lazydevs.agate.ui.charts

import com.lazydevs.agate.battery.BatterySummary
import com.lazydevs.agate.battery.hourMarks
import com.lazydevs.agate.battery.levelPoints
import com.lazydevs.agate.battery.spanFraction
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class ChartsTest {

    @Test
    fun `the scale rounds up to 1, 2 or 5 times a power of ten`() {
        assertEquals(1f, niceMax(0f))
        assertEquals(1f, niceMax(0.8f))
        assertEquals(10f, niceMax(10f))
        assertEquals(20f, niceMax(12f))
        assertEquals(50f, niceMax(21f))
        assertEquals(10_000f, niceMax(8_432f))
        assertEquals(20_000f, niceMax(12_001f))
    }

    @Test
    fun `a tap picks the slot under it, clamped to the chart`() {
        assertEquals(0, nearestIndex(5f, 7, 700f))
        assertEquals(3, nearestIndex(350f, 7, 700f))
        assertEquals(6, nearestIndex(699f, 7, 700f))
        assertEquals(6, nearestIndex(900f, 7, 700f))
        assertEquals(0, nearestIndex(-20f, 7, 700f))
        assertEquals(0, nearestIndex(10f, 0, 700f))
    }

    @Test
    fun `a tap picks the closest reading that has a level`() {
        val points = listOf(LevelPoint(0f, 90f), LevelPoint(0.5f, null), LevelPoint(0.6f, 70f), LevelPoint(1f, 40f))
        assertEquals(0, nearestPoint(points, 0.1f))
        assertEquals(2, nearestPoint(points, 0.48f), "the reading without a level is skipped")
        assertEquals(3, nearestPoint(points, 0.95f))
        assertNull(nearestPoint(listOf(LevelPoint(0.5f, null)), 0.5f))
    }

    private val zone = TimeZone.of("America/Los_Angeles")
    private val now = LocalDateTime(2027, 1, 1, 14, 4).toInstant(zone)

    @Test
    fun `battery readings land across the last day, charging shaded and missing charge kept as a gap`() {
        val hours = listOf(
            BatterySummary.Hour(now - 1.hours, chargePct = 39.0, usedPct = 0.5, charging = false),
            BatterySummary.Hour(now - 24.hours, chargePct = 90.0, usedPct = 0.0, charging = true),
            BatterySummary.Hour(now - 12.hours, chargePct = null, usedPct = 1.0, charging = false),
        )
        val points = levelPoints(hours, now)
        assertEquals(listOf(0f, 0.5f, 23f / 24f), points.map { it.x }, "oldest first")
        assertEquals(listOf(90f, null, 39f), points.map { it.level })
        assertEquals(listOf(true, false, false), points.map { it.shaded })
    }

    @Test
    fun `time marks fall on local whole hours that are a multiple of six`() {
        val marks = hourMarks(now, zone)
        assertEquals(listOf(18, 0, 6, 12), marks.map { it.toLocalDateTime(zone).hour })
        assertEquals(listOf(0), marks.map { it.toLocalDateTime(zone).minute }.distinct())
        assertEquals(1f, spanFraction(now, now))
        assertEquals(0.5f, spanFraction(now - 12.hours, now))
        assertEquals(0f, spanFraction(now - 24.hours, now) , "the day's first minute")
        assertEquals(listOf(12, 18, 0, 6, 12), hourMarks(LocalDateTime(2027, 1, 1, 12, 0).toInstant(zone), zone).map { it.toLocalDateTime(zone).hour }, "marks at both ends when now is on one")
        assertEquals(4, hourMarks(now + 30.minutes, zone).size)
    }

    @Test
    fun `short hours drop the minutes of whole hours only`() {
        assertEquals("6 AM", shortHour("6:00 AM"))
        assertEquals("18", shortHour("18:00"))
        assertEquals("6:30 AM", shortHour("6:30 AM"))
    }
}

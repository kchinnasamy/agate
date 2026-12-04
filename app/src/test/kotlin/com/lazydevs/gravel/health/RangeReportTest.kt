package com.lazydevs.gravel.health

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RangeReportTest {
    private val days = listOf(
        DayActivity("2026-12-01", steps = 8000, distanceCm = 600_000, activeMinutes = 40, kcal = 2100),
        DayActivity("2026-12-02", steps = 0),
        DayActivity("2026-12-03", steps = 4000, distanceCm = 300_000, activeMinutes = 20, kcal = 1900),
    )

    @Test
    fun `totals cover the period and averages only the days with data`() {
        val r = RangeReport(HealthRange.Week, 0, "2026-12-01", "2026-12-07", days = days)
        assertEquals(12_000, r.steps)
        assertEquals(900_000, r.distanceCm)
        assertEquals(60, r.activeMinutes)
        assertEquals(2, r.daysWithData)
        assertEquals(6_000, r.averageSteps)
        assertTrue(r.hasData)
    }

    @Test
    fun `sleep averages skip empty nights and an empty period has no data`() {
        val sleep = listOf(DaySleep("2026-12-01", 7 * 3600, 2 * 3600, 0, 0), DaySleep("2026-12-03", 5 * 3600, 3600, 0, 0))
        val r = RangeReport(HealthRange.Week, 1, "2026-11-24", "2026-11-30", sleep = sleep)
        assertEquals(6 * 3600L, r.averageSleepSeconds)
        assertEquals(5400L, r.averageDeepSeconds)
        assertTrue(r.hasData)
        assertFalse(RangeReport(HealthRange.Day, 3, "2026-11-30", "2026-11-30").hasData)
    }
}

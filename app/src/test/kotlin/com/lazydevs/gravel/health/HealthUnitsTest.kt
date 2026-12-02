package com.lazydevs.gravel.health

import org.junit.Test
import kotlin.test.assertEquals

class HealthUnitsTest {
    @Test
    fun `height formats in both unit systems`() {
        assertEquals("178 cm", HealthUnits.formatHeight(1780, imperial = false))
        assertEquals("5′ 10″", HealthUnits.formatHeight(1780, imperial = true))
    }

    @Test
    fun `height input round-trips`() {
        assertEquals(1780, HealthUnits.heightMm(178.0, imperial = false))
        assertEquals("178", HealthUnits.heightInput(1780, imperial = false))
        assertEquals(1778, HealthUnits.heightMm(70.0, imperial = true))
        assertEquals("70", HealthUnits.heightInput(1778, imperial = true))
    }

    @Test
    fun `weight converts kilograms and pounds`() {
        assertEquals(7250, HealthUnits.weightDag(72.5, imperial = false))
        assertEquals("72.5", HealthUnits.weightInput(7250, imperial = false))
        assertEquals(7257, HealthUnits.weightDag(160.0, imperial = true))
        assertEquals("160", HealthUnits.weightInput(7257, imperial = true))
    }

    @Test
    fun `durations read naturally`() {
        assertEquals("7 h 32 min", HealthUnits.formatDuration(7 * 3600 + 32 * 60))
        assertEquals("45 min", HealthUnits.formatDuration(45 * 60))
    }
}

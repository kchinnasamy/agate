package com.lazydevs.agate.ui.health

import com.lazydevs.agate.health.DayActivity
import com.lazydevs.agate.health.HealthSummary
import com.lazydevs.agate.health.HeartRateInterval
import com.lazydevs.agate.testing.FakeHealthRepository
import com.lazydevs.agate.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import com.lazydevs.agate.health.HealthRange
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HealthViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeHealthRepository()

    @Test
    fun `state mirrors profile, summary and connection`() = runTest(main.dispatcher) {
        val vm = HealthViewModel(repo)
        vm.state.launchIn(backgroundScope)
        repo.connectedFlow.value = true
        repo.summaryFlow.value = HealthSummary(today = DayActivity("2026-12-02", steps = 4321), lastDataEpochSec = 10L)
        assertTrue(vm.state.value.connected)
        assertEquals(4321, vm.state.value.summary.today?.steps)
        assertTrue(vm.state.value.summary.hasData)
    }

    @Test
    fun `edit applies the change to the current profile`() = runTest(main.dispatcher) {
        val vm = HealthViewModel(repo)
        vm.state.launchIn(backgroundScope)
        vm.edit { it.copy(heightMm = 1810, heartRateInterval = HeartRateInterval.Off) }
        assertEquals(1810, repo.profileFlow.value?.heightMm)
        assertEquals(HeartRateInterval.Off, repo.profileFlow.value?.heartRateInterval)
        assertEquals(30, repo.profileFlow.value?.ageYears, "untouched fields keep their values")
    }

    @Test
    fun `sync asks the repository once and clears the busy flag`() = runTest(main.dispatcher) {
        val vm = HealthViewModel(repo)
        vm.state.launchIn(backgroundScope)
        vm.sync()
        assertEquals(1, repo.syncs)
        assertFalse(vm.state.value.syncing)
    }

    @Test
    fun `range and period navigation drive the report`() = runTest(main.dispatcher) {
        val repo = FakeHealthRepository()
        val vm = HealthViewModel(repo)
        vm.state.launchIn(backgroundScope)
        advanceUntilIdle()
        assertEquals(listOf(HealthRange.Day to 0), repo.reports)
        vm.previous(); advanceUntilIdle()
        vm.setRange(HealthRange.Month); advanceUntilIdle()
        vm.next(); advanceUntilIdle()
        assertEquals(listOf(HealthRange.Day to 0, HealthRange.Day to 1, HealthRange.Month to 0), repo.reports, "next at offset 0 does nothing")
        assertEquals(HealthRange.Month, vm.state.value.report?.range)
    }

    @Test
    fun `tapping a day in a week or month opens that day, never a future one`() = runTest(main.dispatcher) {
        val vm = HealthViewModel(repo)
        vm.state.launchIn(backgroundScope)
        val today = kotlinx.datetime.LocalDate.parse("2027-01-01")
        vm.setRange(HealthRange.Week)
        vm.openDay("2026-12-29", today)
        assertEquals(HealthRange.Day to 3, vm.state.value.range to vm.state.value.offset)
        vm.openDay("2027-01-03", today)
        assertEquals(HealthRange.Day to 3, vm.state.value.range to vm.state.value.offset, "a future day is ignored")
        vm.openDay("2027-01-01", today)
        assertEquals(0, vm.state.value.offset)
    }

    @Test
    fun `per-minute records become hourly steps and 15-minute heart rate`() {
        val start = 1_000_000L
        val minutes = listOf(start to 10, start + 59 to 5, start + 3_600 to 7, start + 23 * 3_600 + 10 to 3, start + 24 * 3_600 to 99, start - 60 to 99)
        val hours = com.lazydevs.agate.health.hourlySteps(minutes, start)
        assertEquals(24, hours.size)
        assertEquals(listOf(15L, 7L), hours.take(2))
        assertEquals(3L, hours[23])
        assertEquals(25L, hours.sum(), "records outside the day are left out")
        val heart = com.lazydevs.agate.health.heartPoints(listOf(start to 60, start + 60 to 70, start + 14 * 60 to 0, start + 15 * 60 to 90), start)
        assertEquals(listOf(com.lazydevs.agate.health.HeartPoint(0, 65), com.lazydevs.agate.health.HeartPoint(15, 90)), heart, "minutes without a reading don't pull the average down")
    }
}

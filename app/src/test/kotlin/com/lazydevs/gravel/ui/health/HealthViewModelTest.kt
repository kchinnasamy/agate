package com.lazydevs.gravel.ui.health

import com.lazydevs.gravel.health.DayActivity
import com.lazydevs.gravel.health.HealthSummary
import com.lazydevs.gravel.health.HeartRateInterval
import com.lazydevs.gravel.testing.FakeHealthRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import com.lazydevs.gravel.health.HealthRange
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
}

package com.lazydevs.gravel.ui.weather

import com.lazydevs.gravel.testing.FakeWeatherRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import com.lazydevs.gravel.weather.WeatherState
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class WeatherViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeWeatherRepository()

    @Test
    fun `state mirrors the repository`() = runTest(main.dispatcher) {
        val vm = WeatherViewModel(repo)
        vm.state.launchIn(backgroundScope)
        repo.stateFlow.value = WeatherState(locationName = "Berkeley", currentTemp = 12, lastUpdated = 1L)
        assertEquals("Berkeley", vm.state.value.locationName)
        assertEquals(12, vm.state.value.currentTemp)
    }

    @Test
    fun `enabling refreshes, disabling does not`() = runTest(main.dispatcher) {
        val vm = WeatherViewModel(repo)
        vm.setEnabled(false)
        assertFalse(repo.stateFlow.value.enabled)
        assertEquals(0, repo.refreshes)
        vm.setEnabled(true)
        assertEquals(1, repo.refreshes)
        vm.refresh()
        assertEquals(2, repo.refreshes)
    }
}

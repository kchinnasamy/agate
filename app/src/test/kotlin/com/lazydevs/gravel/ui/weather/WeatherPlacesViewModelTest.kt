package com.lazydevs.gravel.ui.weather

import com.lazydevs.gravel.testing.FakeWeatherRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import com.lazydevs.gravel.weather.WeatherPlace
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeatherPlacesViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun `coordinates are offered without asking the geocoder, names are searched`() = runTest(main.dispatcher) {
        val repo = FakeWeatherRepository()
        repo.searchResults = listOf(WeatherPlace("1", "Paris, France", 48.85, 2.35))
        val vm = WeatherViewModel(repo)
        vm.searchPlaces("48.85, 2.35")
        assertNotNull(vm.search.value.coordinates)
        assertTrue(repo.searches.isEmpty())

        vm.searchPlaces("Paris")
        advanceUntilIdle()
        assertEquals(listOf("Paris"), repo.searches)
        assertEquals("Paris, France", vm.search.value.results.single().name)
        assertNull(vm.search.value.coordinates)
    }

    @Test
    fun `adding and removing a place refreshes and clears the search`() = runTest(main.dispatcher) {
        val repo = FakeWeatherRepository()
        val vm = WeatherViewModel(repo)
        vm.state.launchIn(backgroundScope)
        vm.searchPlaces("Paris")
        vm.addPlace(WeatherPlace("1", "Paris, France", 48.85, 2.35))
        advanceUntilIdle()
        assertEquals(1, vm.state.value.places.size)
        assertEquals("", vm.search.value.query)
        vm.removePlace("1")
        advanceUntilIdle()
        assertTrue(vm.state.value.places.isEmpty())
        assertEquals(2, repo.refreshes)
    }
}

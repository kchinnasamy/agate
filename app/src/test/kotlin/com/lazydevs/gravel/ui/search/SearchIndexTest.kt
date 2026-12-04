package com.lazydevs.gravel.ui.search

import com.lazydevs.gravel.ui.navigation.CallsRoute
import com.lazydevs.gravel.ui.navigation.WeatherRoute
import com.lazydevs.gravel.ui.navigation.WatchSettingsRoute
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SearchIndexTest {
    private val entries = listOf(
        SearchEntry("Weather", "Phone", WeatherRoute, "forecast temperature"),
        SearchEntry("Refresh every", "Phone › Weather", WeatherRoute, "update interval"),
        SearchEntry("Vibration patterns", "Watch › Watch settings", WatchSettingsRoute, "custom pattern"),
        SearchEntry("Phone calls", "Phone", CallsRoute, "answer decline"),
    )

    @Test
    fun `title prefix beats title contains beats keywords and paths`() {
        assertEquals(listOf("Weather", "Refresh every"), SearchIndex.matches(entries, "wea").map { it.title })
        assertEquals(listOf("Vibration patterns"), SearchIndex.matches(entries, "pattern").map { it.title })
        assertEquals(listOf("Weather"), SearchIndex.matches(entries, "FORECAST").map { it.title })
    }

    @Test
    fun `short or empty queries return nothing`() {
        assertTrue(SearchIndex.matches(entries, "").isEmpty())
        assertTrue(SearchIndex.matches(entries, " w ").isEmpty())
    }
}

package com.lazydevs.gravel.settings

import com.lazydevs.gravel.testing.FakeWatchSettingsRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import com.lazydevs.gravel.ui.settings.VibePatternsViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VibeTimingsTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun `parses comma or space separated milliseconds`() {
        assertEquals(listOf(200L, 75L, 200L), VibeTimings.parse("200, 75, 200"))
        assertEquals(listOf(50L, 50L), VibeTimings.parse("50 50"))
        assertNull(VibeTimings.parse(""))
        assertNull(VibeTimings.parse("200, abc"))
        assertNull(VibeTimings.parse("0, 100"), "zero-length steps are rejected")
        assertNull(VibeTimings.parse((1..21).joinToString(",") { "100" }), "too many steps")
        assertEquals("200, 75, 200", VibeTimings.format(listOf(200L, 75L, 200L)))
    }

    @Test
    fun `view model refuses duplicates and bad input, otherwise saves`() = runTest(main.dispatcher) {
        val repo = FakeWatchSettingsRepository()
        repo.vibesFlow.value = VibeOverrides(listOf("Double"), null, null, listOf(VibePatternRow("Double", listOf(200, 75, 200), true)))
        val vm = VibePatternsViewModel(repo)
        vm.patterns.launchIn(backgroundScope)
        assertFalse(vm.add("double", "100, 100"), "name clash, case-insensitive")
        assertFalse(vm.add("Mine", "nope"))
        assertTrue(vm.add(" Mine ", "100, 50, 100"))
        assertEquals(listOf("vibe+:Mine:100,50,100"), repo.calls)
        assertEquals(listOf("Double", "Mine"), vm.patterns.value.map { it.name })
        vm.delete("Mine")
        assertEquals(listOf("Double"), vm.patterns.value.map { it.name })
    }
}

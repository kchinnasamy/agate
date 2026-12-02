package com.lazydevs.gravel.ui.calendar

import com.lazydevs.gravel.testing.FakeCalendarRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CalendarOptionsTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun `pin options round-trip through the repository`() = runTest(main.dispatcher) {
        val repo = FakeCalendarRepository()
        val vm = CalendarViewModel(repo)
        vm.state.launchIn(backgroundScope)
        assertTrue(vm.state.value.options.pins)
        vm.setPins(false)
        vm.setShowDeclined(true)
        vm.setPinColors(false)
        assertFalse(vm.state.value.options.pins)
        assertTrue(vm.state.value.options.showDeclined)
        assertFalse(vm.state.value.options.pinColors)
        assertEquals(listOf("pins:false", "declined:true", "colors:false"), repo.calls)
    }
}

package com.lazydevs.gravel.ui.calendar

import com.lazydevs.gravel.calendar.CalendarRow
import com.lazydevs.gravel.testing.FakeCalendarRepository
import com.lazydevs.gravel.testing.MainDispatcherRule
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class CalendarViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeCalendarRepository()

    @Test
    fun `calendars are grouped by account, accounts sorted case-insensitively`() = runTest(main.dispatcher) {
        val vm = CalendarViewModel(repo)
        vm.state.launchIn(backgroundScope)
        repo.calendarsFlow.value = listOf(
            CalendarRow(1, "Work", "zed@example.com", 1, true),
            CalendarRow(2, "Personal", "Alice@example.com", 2, true),
            CalendarRow(3, "Birthdays", "zed@example.com", 3, false),
        )
        repo.remindersFlow.value = false

        val s = vm.state.value
        assertFalse(s.loading)
        assertFalse(s.reminders)
        assertEquals(listOf("Alice@example.com", "zed@example.com"), s.accounts.map { it.name })
        assertEquals(listOf(1, 3), s.accounts[1].calendars.map { it.id })
    }

    @Test
    fun `toggles are forwarded`() {
        val vm = CalendarViewModel(repo)
        vm.setCalendarEnabled(3, true)
        vm.setReminders(false)
        assertEquals(listOf("cal:3:true", "reminders:false"), repo.calls)
    }
}

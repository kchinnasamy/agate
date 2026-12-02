package com.lazydevs.gravel.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.calendar.CalendarRepository
import com.lazydevs.gravel.calendar.CalendarRow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Calendar sync settings. libpebble3 owns the calendar list and the sync; this maps and writes back. */
class CalendarViewModel(private val repository: CalendarRepository) : ViewModel() {

    val state: StateFlow<CalendarState> = combine(repository.calendars, repository.reminders) { calendars, reminders ->
        CalendarState(loading = false, reminders = reminders, accounts = calendars.groupedByAccount())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarState())

    fun setCalendarEnabled(id: Int, enabled: Boolean) = repository.setCalendarEnabled(id, enabled)
    fun setReminders(enabled: Boolean) = repository.setReminders(enabled)
}

internal fun List<CalendarRow>.groupedByAccount(): List<CalendarAccount> =
    groupBy { it.owner }.map { (owner, list) -> CalendarAccount(owner, list) }.sortedBy { it.name.lowercase() }

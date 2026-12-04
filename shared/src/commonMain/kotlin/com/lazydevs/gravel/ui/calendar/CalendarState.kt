package com.lazydevs.gravel.ui.calendar

import com.lazydevs.gravel.calendar.CalendarOptions
import com.lazydevs.gravel.calendar.CalendarRow

data class CalendarState(
    val loading: Boolean = true,
    val reminders: Boolean = true,
    val options: CalendarOptions = CalendarOptions(),
    val accounts: List<CalendarAccount> = emptyList(),
)

/** Calendars grouped by the account that owns them, as the system calendar app shows them. */
data class CalendarAccount(val name: String, val calendars: List<CalendarRow>)

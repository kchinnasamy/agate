package com.lazydevs.agate.ui.calendar

import com.lazydevs.agate.calendar.CalendarOptions
import com.lazydevs.agate.calendar.CalendarRow

data class CalendarState(
    val loading: Boolean = true,
    val reminders: Boolean = true,
    val options: CalendarOptions = CalendarOptions(),
    val accounts: List<CalendarAccount> = emptyList(),
)

/** Calendars grouped by the account that owns them, as the system calendar app shows them. */
data class CalendarAccount(val name: String, val calendars: List<CalendarRow>)

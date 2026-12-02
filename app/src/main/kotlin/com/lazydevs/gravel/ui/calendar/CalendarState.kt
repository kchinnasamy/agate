package com.lazydevs.gravel.ui.calendar

data class CalendarState(
    val loading: Boolean = true,
    val reminders: Boolean = true,
    val accounts: List<CalendarAccount> = emptyList(),
)

/** Calendars grouped by the account that owns them, as the system calendar app shows them. */
data class CalendarAccount(
    val name: String,
    val calendars: List<CalendarRow>,
)

data class CalendarRow(
    val id: Int,
    val name: String,
    /** ARGB as the calendar provider reports it. */
    val color: Int,
    val enabled: Boolean,
)

package com.lazydevs.gravel.calendar

import kotlinx.coroutines.flow.Flow

data class CalendarRow(val id: Int, val name: String, val owner: String, val color: Int, val enabled: Boolean)

/** Calendar sync settings, free of library types. */
interface CalendarRepository {
    val calendars: Flow<List<CalendarRow>>
    val reminders: Flow<Boolean>

    fun setCalendarEnabled(id: Int, enabled: Boolean)
    fun setReminders(enabled: Boolean)
}

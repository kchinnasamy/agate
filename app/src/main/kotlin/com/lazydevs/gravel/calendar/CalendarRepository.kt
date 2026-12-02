package com.lazydevs.gravel.calendar

import kotlinx.coroutines.flow.Flow

data class CalendarRow(val id: Int, val name: String, val owner: String, val color: Int, val enabled: Boolean)

/** How events reach the watch's timeline. */
data class CalendarOptions(
    val pins: Boolean = true,
    val showDeclined: Boolean = false,
    val pinColors: Boolean = true,
)

/** Calendar sync settings, free of library types. */
interface CalendarRepository {
    val calendars: Flow<List<CalendarRow>>
    val reminders: Flow<Boolean>
    val options: Flow<CalendarOptions>

    fun setCalendarEnabled(id: Int, enabled: Boolean)
    fun setReminders(enabled: Boolean)
    fun setPins(enabled: Boolean)
    fun setShowDeclined(show: Boolean)
    fun setPinColors(enabled: Boolean)
}

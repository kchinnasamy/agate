package com.lazydevs.gravel.calendar

import io.rebble.libpebblecommon.connection.Calendar
import io.rebble.libpebblecommon.connection.LibPebble
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LibPebbleCalendarRepository(
    private val calendar: Calendar,
    private val libPebble: LibPebble,
) : CalendarRepository {

    override val calendars: Flow<List<CalendarRow>> = calendar.calendars().map { list ->
        list.map { CalendarRow(it.id, it.name, it.ownerName, it.color, it.enabled) }
    }

    override val reminders: Flow<Boolean> = libPebble.config.map { it.watchConfig.calendarReminders }

    override fun setCalendarEnabled(id: Int, enabled: Boolean) = calendar.updateCalendarEnabled(id, enabled)

    override fun setReminders(enabled: Boolean) {
        val current = libPebble.config.value
        libPebble.updateConfig(current.copy(watchConfig = current.watchConfig.copy(calendarReminders = enabled)))
    }
}

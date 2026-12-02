package com.lazydevs.gravel.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.rebble.libpebblecommon.connection.Calendar
import io.rebble.libpebblecommon.connection.LibPebble
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Calendar sync settings. libpebble3 owns the calendar list and the sync; this maps and writes back. */
class CalendarViewModel(
    private val calendar: Calendar,
    private val libPebble: LibPebble,
) : ViewModel() {

    val state: StateFlow<CalendarState> = combine(calendar.calendars(), libPebble.config) { calendars, config ->
        CalendarState(
            loading = false,
            reminders = config.watchConfig.calendarReminders,
            accounts = calendars
                .groupBy { it.ownerName }
                .map { (owner, list) ->
                    CalendarAccount(
                        name = owner,
                        calendars = list.map { CalendarRow(it.id, it.name, it.color, it.enabled) },
                    )
                }
                .sortedBy { it.name.lowercase() },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarState())

    fun setCalendarEnabled(id: Int, enabled: Boolean) = calendar.updateCalendarEnabled(id, enabled)

    fun setReminders(enabled: Boolean) {
        val current = libPebble.config.value
        libPebble.updateConfig(current.copy(watchConfig = current.watchConfig.copy(calendarReminders = enabled)))
    }
}

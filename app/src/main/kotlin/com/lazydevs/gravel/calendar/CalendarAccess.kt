package com.lazydevs.gravel.calendar

/**
 * Calendar permission for libpebble3's calendar sync (pins + reminders on the watch). libpebble3
 * needs both READ and WRITE (it writes attendance replies); the UI asks for both at once.
 */
interface CalendarAccess {
    /** Runtime permissions the UI must request, in order. */
    val permissions: List<String>

    val isGranted: Boolean

    /** Call after the user grants: libpebble3 only starts watching the calendar once told. */
    fun onGranted()
}

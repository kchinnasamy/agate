package com.lazydevs.gravel.settings

import io.rebble.libpebblecommon.database.dao.WatchPreference
import io.rebble.libpebblecommon.database.entity.BacklightPresetMode
import io.rebble.libpebblecommon.database.entity.BoolWatchPref
import io.rebble.libpebblecommon.database.entity.DarkModeSetting
import io.rebble.libpebblecommon.database.entity.EnumWatchPref
import io.rebble.libpebblecommon.database.entity.NumberWatchPref
import io.rebble.libpebblecommon.database.entity.QuietTimeSchedule
import io.rebble.libpebblecommon.database.entity.ScheduleWatchPref
import org.junit.Test
import kotlin.test.assertEquals

class WatchPrefVisibilityTest {
    private val weekdayToggle = WatchPreference(BoolWatchPref.QuietTimeWeekdayScheduleEnabled, true)
    private val weekdayHours = WatchPreference(ScheduleWatchPref.QuietTimeWeekdaySchedule, QuietTimeSchedule(22, 0, 7, 0))
    private val weekendToggle = WatchPreference(BoolWatchPref.QuietTimeWeekendScheduleEnabled, false)
    private val weekendHours = WatchPreference(ScheduleWatchPref.QuietTimeWeekendSchedule, null)

    @Test
    fun `schedule hours follow their toggle and only while it is on`() {
        val shown = listOf(weekendHours, weekdayToggle, weekendToggle, weekdayHours).visibleToTheUser().map { it.pref }
        assertEquals(
            listOf(BoolWatchPref.QuietTimeWeekdayScheduleEnabled, ScheduleWatchPref.QuietTimeWeekdaySchedule, BoolWatchPref.QuietTimeWeekendScheduleEnabled),
            shown,
        )
    }

    @Test
    fun `dark mode schedule appears only when dark mode is scheduled`() {
        val hours = WatchPreference(ScheduleWatchPref.DarkModeSchedule, null)
        assertEquals(1, listOf(WatchPreference(EnumWatchPref.DarkMode, DarkModeSetting.On), hours).visibleToTheUser().size)
        assertEquals(2, listOf(WatchPreference(EnumWatchPref.DarkMode, DarkModeSetting.Scheduled), hours).visibleToTheUser().size)
    }

    @Test
    fun `a backlight preset hides the values the watch overwrites`() {
        val detail = WatchPreference(NumberWatchPref.BacklightTimeoutMs, 3000L)
        assertEquals(1, listOf(WatchPreference(EnumWatchPref.BacklightPreset, BacklightPresetMode.Standard), detail).visibleToTheUser().size)
        assertEquals(2, listOf(WatchPreference(EnumWatchPref.BacklightPreset, BacklightPresetMode.Advanced), detail).visibleToTheUser().size)
    }

    @Test
    fun `touch navigation hides when touch is off`() {
        val nav = WatchPreference(BoolWatchPref.TouchNavigationMenu, true)
        assertEquals(1, listOf(WatchPreference(BoolWatchPref.TouchEnabled, false), nav).visibleToTheUser().size)
        assertEquals(2, listOf(WatchPreference(BoolWatchPref.TouchEnabled, true), nav).visibleToTheUser().size)
    }
}

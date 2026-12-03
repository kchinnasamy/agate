package com.lazydevs.gravel.settings

import io.rebble.libpebblecommon.database.dao.WatchPreference
import io.rebble.libpebblecommon.database.entity.BacklightPresetMode
import io.rebble.libpebblecommon.database.entity.BoolWatchPref
import io.rebble.libpebblecommon.database.entity.DarkModeSetting
import io.rebble.libpebblecommon.database.entity.EnumWatchPref
import io.rebble.libpebblecommon.database.entity.NumberWatchPref
import io.rebble.libpebblecommon.database.entity.RgbColorWatchPref
import io.rebble.libpebblecommon.database.entity.ScheduleWatchPref
import io.rebble.libpebblecommon.database.entity.WatchPref

/*
 * Which preferences to show, following what the watch actually honours: a backlight preset
 * overwrites the detailed backlight values, touch navigation means nothing with touch off, the
 * night colour and its times only matter while the night colour is on, and schedule hours only
 * while their schedule is enabled. Same rules as the Core Devices app.
 */

private val PRESET_MANAGED_BACKLIGHT = setOf<WatchPref<*>>(
    BoolWatchPref.AmbientLightSensor, BoolWatchPref.BacklightMotion, EnumWatchPref.BacklightIntensity,
    EnumWatchPref.DynamicBacklightMode, EnumWatchPref.BacklightTouch, NumberWatchPref.BacklightTimeoutMs,
)

private val SUN_TIMES = setOf<WatchPref<*>>(NumberWatchPref.BacklightColorSunriseMinute, NumberWatchPref.BacklightColorSunsetMinute)

private val SCHEDULE_FOR_TOGGLE = mapOf<WatchPref<*>, WatchPref<*>>(
    BoolWatchPref.QuietTimeWeekdayScheduleEnabled to ScheduleWatchPref.QuietTimeWeekdaySchedule,
    BoolWatchPref.QuietTimeWeekendScheduleEnabled to ScheduleWatchPref.QuietTimeWeekendSchedule,
    EnumWatchPref.DarkMode to ScheduleWatchPref.DarkModeSchedule,
)

internal fun List<WatchPreference<*>>.visibleToTheUser(): List<WatchPreference<*>> {
    val preset = firstOrNull { it.pref == EnumWatchPref.BacklightPreset }?.valueOrDefault()
    val touch = firstOrNull { it.pref == BoolWatchPref.TouchEnabled }?.valueOrDefault()
    val night = firstOrNull { it.pref == BoolWatchPref.BacklightColorDayNightEnabled }?.valueOrDefault() == true
    val schedules = filter { it.pref is ScheduleWatchPref }
    return filterNot { it.pref.isDebugSetting }
        .filterNot { preset != BacklightPresetMode.Advanced && it.pref in PRESET_MANAGED_BACKLIGHT }
        .filterNot { touch == false && it.pref == BoolWatchPref.TouchNavigationMenu }
        .filterNot { !night && (it.pref == RgbColorWatchPref.BacklightColorNight || it.pref in SUN_TIMES) }
        .filterNot { it.pref is ScheduleWatchPref }
        .flatMap { item ->
            val on = item.valueOrDefault().let { it == true || it == DarkModeSetting.Scheduled }
            val hours = SCHEDULE_FOR_TOGGLE[item.pref]?.takeIf { on }?.let { pref -> schedules.firstOrNull { it.pref == pref } }
            listOfNotNull(item, hours)
        }
}

package com.lazydevs.gravel.settings

import kotlinx.coroutines.flow.Flow

/** One watch preference as the UI renders it. */
sealed interface PrefRow {
    val id: String
    val name: String

    data class Toggle(override val id: String, override val name: String, val value: Boolean) : PrefRow
    data class Choice(override val id: String, override val name: String, val options: List<ChoiceOption>, val selected: Int) : PrefRow
    data class Number(override val id: String, override val name: String, val value: Long, val min: Int, val max: Int, val unit: String) : PrefRow
    data class Color(override val id: String, override val name: String, val rgb: UInt, val presets: List<ColorPreset>) : PrefRow
}

data class ChoiceOption(val code: Int, val label: String)

/** A named 24-bit RGB colour (0xRRGGBB). */
data class ColorPreset(val rgb: UInt, val label: String)

/** Vibration pattern overrides kept in libpebble3's config; null means the watch default. */
data class VibeOverrides(val patterns: List<String>, val notification: String?, val calendar: String?)

/** Settings synced to the watch, free of library types. */
interface WatchSettingsRepository {
    val prefs: Flow<List<PrefRow>>
    val vibes: Flow<VibeOverrides>

    fun setToggle(id: String, value: Boolean)
    fun setChoice(id: String, code: Int)
    fun setNumber(id: String, value: Long)
    fun setColor(id: String, rgb: UInt)
    fun setNotificationVibe(pattern: String?)
    fun setCalendarVibe(pattern: String?)
}

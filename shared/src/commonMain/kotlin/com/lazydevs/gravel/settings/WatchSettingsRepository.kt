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
    /** Quick Launch slot: which app or system shortcut a button hold/tap opens; null = none. */
    data class Shortcut(override val id: String, override val name: String, val selected: String?, val options: List<ShortcutOption>) : PrefRow
    /** A daily time window; an end before the start runs overnight. */
    data class Schedule(override val id: String, override val name: String, val fromHour: Int, val fromMinute: Int, val toHour: Int, val toMinute: Int) : PrefRow {
        fun label(): String = "${pad2(fromHour)}:${pad2(fromMinute)} – ${pad2(toHour)}:${pad2(toMinute)}"
    }
}

data class ShortcutOption(val uuid: String?, val label: String)

data class ChoiceOption(val code: Int, val label: String)

/** A named 24-bit RGB colour (0xRRGGBB). */
data class ColorPreset(val rgb: UInt, val label: String)

/** One vibration pattern: alternating vibrate/pause durations in milliseconds. */
data class VibePatternRow(val name: String, val timings: List<Long>, val bundled: Boolean)

/** Vibration pattern overrides kept in libpebble3's config; null means the watch default. */
data class VibeOverrides(
    val patterns: List<String>,
    val notification: String?,
    val calendar: String?,
    val details: List<VibePatternRow> = emptyList(),
)

/** Parses and formats the "200, 75, 200" notation the pattern editor uses. */
object VibeTimings {
    const val MAX_STEPS = 20
    const val MAX_STEP_MS = 10_000L

    fun parse(text: String): List<Long>? {
        val parts = text.split(',', ' ', ';', '·').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty() || parts.size > MAX_STEPS) return null
        val values = parts.map { it.toLongOrNull() ?: return null }
        return if (values.all { it in 1..MAX_STEP_MS }) values else null
    }

    fun format(timings: List<Long>): String = timings.joinToString(", ")
}

/** Settings synced to the watch, free of library types. */
interface WatchSettingsRepository {
    val prefs: Flow<List<PrefRow>>
    val vibes: Flow<VibeOverrides>

    fun setToggle(id: String, value: Boolean)
    fun setChoice(id: String, code: Int)
    fun setNumber(id: String, value: Long)
    fun setColor(id: String, rgb: UInt)
    fun setShortcut(id: String, uuid: String?)
    fun setSchedule(id: String, fromHour: Int, fromMinute: Int, toHour: Int, toMinute: Int)
    /** Every watch preference back to the firmware default. */
    suspend fun resetToDefaults()
    fun setNotificationVibe(pattern: String?)
    fun setCalendarVibe(pattern: String?)
    fun addVibePattern(name: String, timings: List<Long>)
    fun deleteVibePattern(name: String)
}


private fun pad2(n: Int): String = n.toString().padStart(2, '0')

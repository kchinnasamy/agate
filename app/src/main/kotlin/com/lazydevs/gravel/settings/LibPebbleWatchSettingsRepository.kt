package com.lazydevs.gravel.settings

import io.rebble.libpebblecommon.connection.LibPebble
import io.rebble.libpebblecommon.connection.Vibrations
import io.rebble.libpebblecommon.connection.WatchPrefs
import io.rebble.libpebblecommon.database.dao.WatchPreference
import io.rebble.libpebblecommon.database.entity.BoolWatchPref
import io.rebble.libpebblecommon.database.entity.EnumWatchPref
import io.rebble.libpebblecommon.database.entity.NumberWatchPref
import io.rebble.libpebblecommon.database.entity.RgbColorWatchPref
import io.rebble.libpebblecommon.database.entity.WatchPref
import io.rebble.libpebblecommon.database.entity.WatchPrefEnum
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Maps libpebble3's typed watch preferences to rows; unsupported kinds and debug prefs are left out. */
class LibPebbleWatchSettingsRepository(
    private val watchPrefs: WatchPrefs,
    private val vibrations: Vibrations,
    private val libPebble: LibPebble,
) : WatchSettingsRepository {

    override val prefs: Flow<List<PrefRow>> = watchPrefs.watchPrefs.map { list ->
        list.mapNotNull { it.toRow() }
    }

    override val vibes: Flow<VibeOverrides> = combine(vibrations.vibePatterns(), libPebble.config) { patterns, config ->
        VibeOverrides(
            patterns = patterns.map { it.name },
            notification = config.notificationConfig.overrideDefaultVibePattern,
            calendar = config.watchConfig.overrideCalendarVibePattern,
            details = patterns.map { VibePatternRow(it.name, it.pattern, it.bundled) },
        )
    }

    override fun setToggle(id: String, value: Boolean) {
        (WatchPref.from(id) as? BoolWatchPref)?.let { watchPrefs.setWatchPref(WatchPreference(it, value)) }
    }

    override fun setChoice(id: String, code: Int) {
        val pref = WatchPref.from(id) as? EnumWatchPref ?: return
        val option = pref.options.firstOrNull { it.code.toInt() == code } ?: return
        watchPrefs.setWatchPref(WatchPreference(pref, option))
    }

    override fun setNumber(id: String, value: Long) {
        (WatchPref.from(id) as? NumberWatchPref)?.let { watchPrefs.setWatchPref(WatchPreference(it, value)) }
    }

    override fun setColor(id: String, rgb: UInt) {
        (WatchPref.from(id) as? RgbColorWatchPref)?.let { watchPrefs.setWatchPref(WatchPreference(it, rgb)) }
    }

    override fun setNotificationVibe(pattern: String?) {
        val c = libPebble.config.value
        libPebble.updateConfig(c.copy(notificationConfig = c.notificationConfig.copy(overrideDefaultVibePattern = pattern)))
    }

    override fun setCalendarVibe(pattern: String?) {
        val c = libPebble.config.value
        libPebble.updateConfig(c.copy(watchConfig = c.watchConfig.copy(overrideCalendarVibePattern = pattern)))
    }

    override fun addVibePattern(name: String, timings: List<Long>) = vibrations.addCustomVibePattern(name, timings)

    override fun deleteVibePattern(name: String) = vibrations.deleteCustomPattern(name)
}

@Suppress("UNCHECKED_CAST")
private fun WatchPreference<*>.toRow(): PrefRow? {
    val p = pref
    if (p.isDebugSetting) return null
    return when (p) {
        is BoolWatchPref -> PrefRow.Toggle(p.id, p.displayName, (this as WatchPreference<Boolean>).valueOrDefault())
        is EnumWatchPref -> PrefRow.Choice(
            p.id, p.displayName,
            p.options.map { ChoiceOption(it.code.toInt(), it.displayName) },
            (this as WatchPreference<WatchPrefEnum>).valueOrDefault().code.toInt(),
        )
        is NumberWatchPref -> PrefRow.Number(p.id, p.displayName, (this as WatchPreference<Long>).valueOrDefault(), p.min, p.max, p.unit)
        is RgbColorWatchPref -> PrefRow.Color(
            p.id, p.displayName, (this as WatchPreference<UInt>).valueOrDefault(),
            p.presets.map { ColorPreset(it.rgb and 0xFFFFFFu, it.displayName) },
        )
        else -> null
    }
}

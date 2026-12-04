package com.lazydevs.gravel.notifications

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * When each app's temporary mute ends, in epoch millis. libpebble3 only knows muted or not, so
 * Gravel keeps the clock: the app is muted in the library now and unmuted again when this says so.
 */
interface TempMuteStore {
    val untilByPackage: Flow<Map<String, Long>>
    fun current(): Map<String, Long>
    fun set(packageName: String, untilEpochMillis: Long)
    fun remove(packageName: String)
}

class PrefsTempMuteStore(context: Context) : TempMuteStore {
    private val prefs = context.getSharedPreferences("notification_mutes", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(load())
    override val untilByPackage: Flow<Map<String, Long>> = state.asStateFlow()

    private fun load(): Map<String, Long> = prefs.all.mapNotNull { (k, v) -> (v as? Long)?.let { k to it } }.toMap()

    override fun current(): Map<String, Long> = state.value

    override fun set(packageName: String, untilEpochMillis: Long) {
        prefs.edit().putLong(packageName, untilEpochMillis).apply()
        state.value = state.value + (packageName to untilEpochMillis)
    }

    override fun remove(packageName: String) {
        prefs.edit().remove(packageName).apply()
        state.value = state.value - packageName
    }
}

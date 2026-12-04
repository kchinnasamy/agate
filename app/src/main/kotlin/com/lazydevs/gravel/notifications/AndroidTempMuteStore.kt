package com.lazydevs.gravel.notifications

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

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

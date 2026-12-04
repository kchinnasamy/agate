package com.lazydevs.gravel.settings

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Phone-side alerts Gravel raises on its own, not through libpebble3. */
interface AlertPrefs {
    val notifyFullCharge: Flow<Boolean>
    fun isNotifyFullCharge(): Boolean
    fun setNotifyFullCharge(enabled: Boolean)
}

class PrefsAlertPrefs(context: Context) : AlertPrefs {
    private val prefs = context.getSharedPreferences("gravel_alerts", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(prefs.getBoolean(KEY_FULL_CHARGE, true))
    override val notifyFullCharge: Flow<Boolean> = state.asStateFlow()
    override fun isNotifyFullCharge(): Boolean = state.value
    override fun setNotifyFullCharge(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FULL_CHARGE, enabled).apply()
        state.value = enabled
    }

    private companion object {
        const val KEY_FULL_CHARGE = "notify_full_charge"
    }
}

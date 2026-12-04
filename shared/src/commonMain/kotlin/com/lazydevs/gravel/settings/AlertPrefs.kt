package com.lazydevs.gravel.settings

import kotlinx.coroutines.flow.Flow

/** Phone-side alerts Gravel raises on its own, not through libpebble3. */
interface AlertPrefs {
    val notifyFullCharge: Flow<Boolean>
    fun isNotifyFullCharge(): Boolean
    fun setNotifyFullCharge(enabled: Boolean)
}

package com.lazydevs.agate.settings

import kotlinx.coroutines.flow.Flow

/** Phone-side alerts Agate raises on its own, not through libpebble3. */
interface AlertPrefs {
    val notifyFullCharge: Flow<Boolean>
    fun isNotifyFullCharge(): Boolean
    fun setNotifyFullCharge(enabled: Boolean)
}

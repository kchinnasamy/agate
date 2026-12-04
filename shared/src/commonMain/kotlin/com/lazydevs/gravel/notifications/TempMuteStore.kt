package com.lazydevs.gravel.notifications

import kotlinx.coroutines.flow.Flow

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

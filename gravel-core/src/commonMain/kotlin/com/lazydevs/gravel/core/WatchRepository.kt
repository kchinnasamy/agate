package com.lazydevs.gravel.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** A watch as the app sees it: paired or merely nearby, and how it is linked right now. */
data class WatchSummary(
    val id: String,
    val name: String,
    val paired: Boolean,
    val link: WatchLink,
    val firmware: String? = null,
    val failure: String? = null,
    /** Battery percentage while connected, if the watch has reported it. */
    val battery: Int? = null,
    /** The last attempt failed at pairing: the watch no longer trusts this phone. Forget and pair again. */
    val pairingLost: Boolean = false,
    /** Consecutive failed connection attempts; 0 once connected. */
    val failures: Int = 0,
    val nickname: String? = null,
)

/** A watch screen capture, ARGB pixels row by row. */
class Screenshot(val width: Int, val height: Int, val pixels: IntArray)

/** Something libpebble3 wants the user to see, e.g. a failed install; [downloadUrl] for a missing companion app. */
data class UserError(val message: String, val downloadUrl: String? = null)

enum class WatchLink { Connected, Connecting, Disconnected }

/**
 * Everything the UI needs to know or do about watches, free of library types so it can be faked
 * in tests. [GravelConnection] is the real implementation on top of libpebble3.
 */
interface WatchRepository {
    val watches: Flow<List<WatchSummary>>
    val isScanning: StateFlow<Boolean>
    val bluetoothOn: StateFlow<Boolean>

    fun startScan()
    fun stopScan()

    /** Connect a paired watch, or pair a nearby one. */
    fun connect(id: String)
    fun disconnect(id: String)
    fun forget(id: String)

    /** A name of the user's choosing; null restores the watch's own. */
    fun rename(id: String, nickname: String?)
    /** Null unless the watch is connected and answered. */
    suspend fun screenshot(id: String): Screenshot?
    /** Other installed apps that would fight Gravel for the Bluetooth connection, by name. */
    val otherCompanionApps: Flow<List<String>>
    val errors: Flow<UserError>
}

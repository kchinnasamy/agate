package com.lazydevs.gravel.voice

import kotlinx.coroutines.flow.StateFlow

/**
 * Watch dictation readiness. Android only lets an app use speech recognition from the background
 * while it runs a microphone-type foreground service, so "enabled" means that service is running.
 * The service can only be started while the app is in the foreground, hence a user action.
 */
interface VoiceStatus {
    /** False where the platform has no dictation support yet; the row is hidden. */
    val isSupported: Boolean get() = true

    /** Runtime permission the UI must request before [start]. */
    val permission: String

    val isPermissionGranted: Boolean

    val isActive: StateFlow<Boolean>

    /** The user turned dictation on at some point (so an inactive service is worth flagging). */
    val isWanted: Boolean

    fun start()

    /** Try to bring dictation back without user interaction; false when Android does not allow it. */
    fun restoreIfWanted(): Boolean
}

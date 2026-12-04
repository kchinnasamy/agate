package com.lazydevs.gravel.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import kotlinx.coroutines.flow.StateFlow

class AndroidVoiceStatus(
    private val context: Context,
    private val preferences: VoicePreferences,
) : VoiceStatus {
    override val permission: String = Manifest.permission.RECORD_AUDIO

    override val isPermissionGranted: Boolean
        get() = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    override val isActive: StateFlow<Boolean> get() = VoiceService.active

    override val isWanted: Boolean get() = preferences.dictationWanted

    override fun start() {
        preferences.dictationWanted = true
        startService()
    }

    /**
     * Restarts dictation after a reboot, update or process death. Android refuses a microphone
     * service started from the background (even for companion apps), so call this only while
     * Gravel is in the foreground.
     */
    override fun restoreIfWanted(): Boolean {
        if (!preferences.dictationWanted || !isPermissionGranted || VoiceService.active.value) return false
        return try {
            startService()
            true
        } catch (e: Exception) {
            Log.w(TAG, "could not restore dictation from the background: ${e.javaClass.simpleName}")
            false
        }
    }

    private fun startService() {
        context.startForegroundService(Intent(context, VoiceService::class.java))
    }

    private companion object {
        const val TAG = "GravelVoice"
    }
}

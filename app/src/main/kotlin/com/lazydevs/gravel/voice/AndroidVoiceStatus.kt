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
     * Restore after a reboot/update. Android only allows a microphone service to start from the
     * background for companion apps; anywhere else this throws and the user re-enables by hand.
     */
    override fun restoreIfWanted(): Boolean {
        if (!preferences.dictationWanted || !isPermissionGranted) return false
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

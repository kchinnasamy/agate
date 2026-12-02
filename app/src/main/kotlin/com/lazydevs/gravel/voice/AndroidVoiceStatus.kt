package com.lazydevs.gravel.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import kotlinx.coroutines.flow.StateFlow

class AndroidVoiceStatus(private val context: Context) : VoiceStatus {
    override val permission: String = Manifest.permission.RECORD_AUDIO

    override val isPermissionGranted: Boolean
        get() = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    override val isActive: StateFlow<Boolean> get() = VoiceService.active

    override fun start() {
        context.startForegroundService(Intent(context, VoiceService::class.java))
    }
}

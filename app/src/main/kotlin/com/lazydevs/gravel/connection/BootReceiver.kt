package com.lazydevs.gravel.connection

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.lazydevs.gravel.appGraph
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * Brings the watch connection back after a reboot or an app update. Only starts the foreground
 * service when libpebble3 already knows a watch, so a never-set-up install stays silent.
 * (A connectedDevice foreground service may be started from BOOT_COMPLETED on all supported
 * Android versions; the microphone/dataSync restrictions do not apply to it.)
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return
        val pendingResult = goAsync() // keeps the process alive while we wait for the DB
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val graph = appContext.appGraph
                if (graph.connection.hasKnownWatch(DB_LOAD_TIMEOUT)) {
                    Log.i(TAG, "${intent.action}: known watch found, starting connection service")
                    GravelConnectionService.start(appContext)
                    // Allowed from the background only once the watch is a companion device.
                    if (graph.companionLink.isLinked) {
                        Log.i(TAG, "dictation restored: ${graph.voiceStatus.restoreIfWanted()}")
                    }
                } else {
                    Log.i(TAG, "${intent.action}: no known watch, not starting")
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = "GravelBoot"
        val HANDLED_ACTIONS = setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED)
        // Receivers get ~10 s; libpebble3 loads known watches from Room well inside that.
        val DB_LOAD_TIMEOUT = 5.seconds
    }
}

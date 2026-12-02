@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)

package com.lazydevs.gravel

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import io.rebble.libpebblecommon.connection.ConnectedPebbleDevice
import io.rebble.libpebblecommon.connection.ConnectingPebbleDevice
import kotlinx.coroutines.launch

/**
 * The reason Gravel is a real app and not the Activity-only spike: a foreground service of type
 * connectedDevice keeps the process (and therefore libpebble3's BLE connection) alive while the
 * app is backgrounded. It owns the scan -> connect -> reconnect lifecycle.
 */
class GravelConnectionService : LifecycleService() {

    private var started = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        startForegroundNotification("Starting…")

        if (!started) {
            started = true
            val lib = gravelLib
            Log.i(TAG, "service: startBleScan()")
            lib.startBleScan()

            val attempted = mutableSetOf<Any>()
            lifecycleScope.launch {
                lib.watches.collect { devices ->
                    var connected = 0
                    for (d in devices) {
                        val active = d is ConnectingPebbleDevice || d is ConnectedPebbleDevice
                        if (d is ConnectedPebbleDevice) connected++
                        if (!active && attempted.add(d.identifier)) {
                            Log.i(TAG, "service: connect() '${d.name}' (${d.identifier})")
                            d.connect()
                        }
                    }
                    val names = devices.filterIsInstance<ConnectedPebbleDevice>().joinToString { it.name }
                    updateNotification(
                        if (connected > 0) "Connected: $names" else "Searching for your watch…"
                    )
                }
            }
        }
        // Sticky: Android restarts the service (and thus re-establishes the connection) if killed.
        return START_STICKY
    }

    private fun startForegroundNotification(text: String) {
        val notif = buildNotification(text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun updateNotification(text: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(text))
    }

    private fun buildNotification(text: String): android.app.Notification {
        val tap = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Gravel")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setOngoing(true)
            .setContentIntent(tap)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Watch connection", NotificationManager.IMPORTANCE_LOW,
            ).apply { description = "Keeps your Pebble connected in the background" }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "gravel_connection"
        private const val NOTIF_ID = 1

        fun start(context: Context) {
            val intent = Intent(context, GravelConnectionService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}

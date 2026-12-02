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
import kotlinx.coroutines.launch

/**
 * Keeps the process (and therefore the libpebble3 BLE connection) alive while the app is
 * backgrounded, via a foreground service of type connectedDevice. The scan/connect logic lives
 * in the shared :gravel-core layer; this just drives it and surfaces status in a notification.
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
            val conn = gravelConnection
            conn.startScan()
            conn.autoConnect()
            lifecycleScope.launch {
                conn.watches.collect { devices ->
                    val connected = devices.filterIsInstance<ConnectedPebbleDevice>()
                    updateNotification(
                        if (connected.isNotEmpty()) "Connected: ${connected.joinToString { it.name }}"
                        else "Searching for your watch…"
                    )
                }
            }
            Log.i("Gravel", "service started")
        }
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

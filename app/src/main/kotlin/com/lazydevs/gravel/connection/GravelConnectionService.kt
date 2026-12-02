package com.lazydevs.gravel.connection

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
import com.lazydevs.gravel.R
import com.lazydevs.gravel.appGraph
import com.lazydevs.gravel.ui.MainActivity
import com.lazydevs.gravel.core.WatchLink
import com.lazydevs.gravel.core.WatchSummary
import kotlinx.coroutines.flow.combine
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
        startForegroundNotification(getString(R.string.notification_starting))

        if (!started) {
            started = true
            val graph = appGraph
            val conn = graph.connection
            // libpebble3 reconnects paired watches by itself; scanning/pairing is a user action.
            graph.companionLink.observePresence()
            graph.weatherRepository.start(lifecycleScope)
            graph.healthRepository.start(lifecycleScope)
            lifecycleScope.launch {
                combine(conn.watches, graph.voiceStatus.isActive) { watches, voiceActive ->
                    connectionNotificationText(watches, dictationWanted = graph.voiceStatus.isWanted, dictationActive = voiceActive)
                }.collect { updateNotification(it.render()) }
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
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setContentIntent(tap)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, getString(R.string.notification_channel_connection), NotificationManager.IMPORTANCE_LOW,
            ).apply { description = getString(R.string.notification_channel_connection_description) }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    private fun ConnectionNotice.render(): String = when (this) {
        ConnectionNotice.Disconnected -> getString(R.string.notification_disconnected)
        is ConnectionNotice.Connected -> getString(R.string.notification_connected, names)
        is ConnectionNotice.DictationOff -> getString(R.string.notification_dictation_off, names)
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

/** What the persistent notification should say; pure so it can be unit-tested. */
sealed interface ConnectionNotice {
    data object Disconnected : ConnectionNotice
    data class Connected(val names: String) : ConnectionNotice
    /** microPebble-style nag: dictation was on, its service is not running, and only a tap can restart it. */
    data class DictationOff(val names: String) : ConnectionNotice
}

internal fun connectionNotificationText(
    watches: List<WatchSummary>,
    dictationWanted: Boolean,
    dictationActive: Boolean,
): ConnectionNotice {
    val connected = watches.filter { it.paired && it.link == WatchLink.Connected }
    if (connected.isEmpty()) return ConnectionNotice.Disconnected
    val names = connected.joinToString { it.name }
    return if (dictationWanted && !dictationActive) ConnectionNotice.DictationOff(names) else ConnectionNotice.Connected(names)
}

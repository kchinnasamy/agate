package com.lazydevs.agate.connection

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.lazydevs.agate.R
import com.lazydevs.agate.appGraph
import com.lazydevs.agate.di.AppGraph
import com.lazydevs.agate.ui.MainActivity
import com.lazydevs.agate.voice.VoiceService
import com.lazydevs.agate.core.WatchLink
import com.lazydevs.agate.core.WatchSummary
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Keeps the process (and therefore the libpebble3 BLE connection) alive while the app is
 * backgrounded, via a foreground service of type connectedDevice. The scan/connect logic lives
 * in the shared :agate-core layer; this just drives it and surfaces status in a notification.
 */
class AgateConnectionService : LifecycleService() {

    private var started = false

    /** What the notification says now; a repeat start (the watch reappearing) posts it again. */
    private var noticeText: String? = null
    private var noticeDictationAction = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onDestroy() {
        running = false
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        // A connectedDevice foreground service is refused without Bluetooth permission, and a
        // sticky service that throws here would be restarted into the same crash. Bow out instead;
        // MainActivity starts us again once the permission is granted.
        if (!hasBluetoothPermission(this) || !startForegroundNotification(noticeText ?: getString(R.string.notification_starting), noticeDictationAction)) {
            Log.w("Agate", "service not started: Bluetooth permission missing")
            stopSelf()
            return START_NOT_STICKY
        }

        if (!started) {
            started = true
            running = true
            val graph = appGraph
            val conn = graph.connection
            // libpebble3 reconnects paired watches by itself; scanning/pairing is a user action.
            graph.companionLink.observePresence()
            conn.connectNeverConnectedWatches(lifecycleScope)
            graph.weatherRepository.start(lifecycleScope)
            graph.healthRepository.start(lifecycleScope)
            graph.notificationSettings.startMuteExpiry(lifecycleScope)
            watchFullCharge(graph)
            lifecycleScope.launch {
                combine(conn.watches, graph.voiceStatus.isActive) { watches, voiceActive ->
                    connectionNotificationText(watches, dictationWanted = graph.voiceStatus.isWanted, dictationActive = voiceActive)
                }.collect { updateNotification(it.render(), dictationAction = it is ConnectionNotice.DictationOff) }
            }
            Log.i("Agate", "service started")
        }
        return START_STICKY
    }

    /** False when the system refuses the foreground start (permission revoked meanwhile). */
    /** One "fully charged" notification per charge, per connected watch, when the user wants it. */
    private fun watchFullCharge(graph: AppGraph) {
        val notifier = BatteryChargedNotifier { name -> postFullCharge(name) }
        lifecycleScope.launch {
            graph.connection.watches.collect { list ->
                list.filter { it.paired }.forEach { w ->
                    if (w.link == WatchLink.Connected) notifier.onBatteryLevel(w.id, w.name, w.battery) else notifier.forget(w.id)
                }
            }
        }
    }

    private fun postFullCharge(watchName: String) {
        if (!appGraph.alertPrefs.isNotifyFullCharge()) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel(ALERTS_CHANNEL_ID, getString(R.string.notification_channel_alerts), NotificationManager.IMPORTANCE_DEFAULT))
        }
        val notif = NotificationCompat.Builder(this, ALERTS_CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_full_charge_title, watchName))
            .setContentText(getString(R.string.notification_full_charge_text))
            .setSmallIcon(R.drawable.ic_notification)
            .setAutoCancel(true)
            .build()
        nm.notify(FULL_CHARGE_NOTIF_ID, notif)
    }

    private fun startForegroundNotification(text: String, dictationAction: Boolean = false): Boolean {
        val notif = buildNotification(text, dictationAction)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
            } else {
                startForeground(NOTIF_ID, notif)
            }
            true
        } catch (e: SecurityException) {
            Log.w("Agate", "startForeground refused", e)
            false
        }
    }

    private fun updateNotification(text: String, dictationAction: Boolean = false) {
        noticeText = text
        noticeDictationAction = dictationAction
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(text, dictationAction))
    }

    private fun buildNotification(text: String, dictationAction: Boolean = false): android.app.Notification {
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
            .apply {
                // A tap on a notification action may start the microphone service from the background.
                if (dictationAction) addAction(
                    0, getString(R.string.notification_action_dictation_on),
                    PendingIntent.getForegroundService(this@AgateConnectionService, 0, Intent(this@AgateConnectionService, VoiceService::class.java), PendingIntent.FLAG_IMMUTABLE),
                )
            }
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
        /** True from the first successful start until the service is destroyed. */
        @Volatile
        var running = false
            private set

        private const val CHANNEL_ID = "agate_connection"
        private const val ALERTS_CHANNEL_ID = "agate_alerts"
        private const val NOTIF_ID = 1
        private const val FULL_CHARGE_NOTIF_ID = 2

        /** Bluetooth permission is what the connectedDevice service type is granted on. */
        fun hasBluetoothPermission(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

        /** No-op until Bluetooth permission is granted; the service could not run anyway. */
        fun start(context: Context) {
            if (!hasBluetoothPermission(context)) {
                Log.i("Agate", "not starting service: Bluetooth permission missing")
                return
            }
            val intent = Intent(context, AgateConnectionService::class.java)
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

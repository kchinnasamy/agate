package com.lazydevs.gravel.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.companion.CompanionDeviceManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.lazydevs.gravel.R
import io.rebble.libpebblecommon.notification.LibPebbleNotificationListener

class AndroidNotificationsStatus(private val context: Context) : NotificationsStatus {

    private val listener: ComponentName
        get() = LibPebbleNotificationListener.componentName(context)

    override val isAccessGranted: Boolean
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            context.getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(listener)
        } else {
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        }

    /**
     * With a companion-device association the OS offers an in-app dialog (what microPebble uses);
     * without one, fall back to Settings, deep-linked to our listener where supported.
     */
    override fun requestAccess() {
        val cdm = context.getSystemService(CompanionDeviceManager::class.java)
        val hasAssociation = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) cdm.myAssociations.isNotEmpty()
            else @Suppress("DEPRECATION") cdm.associations.isNotEmpty()
        }.getOrDefault(false)

        if (hasAssociation) {
            cdm.requestNotificationAccess(listener)
            return
        }
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listener.flattenToString())
        } else {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    override fun sendTestNotification() {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(
                TEST_CHANNEL_ID,
                context.getString(R.string.notification_channel_test),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        // A free-form reply action makes the watch offer Reply -> voice, so this also exercises dictation.
        val replyIntent = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, TestReplyReceiver::class.java).setAction(TestReplyReceiver.ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        val replyLabel = context.getString(R.string.test_notification_reply_label)
        val replyAction = NotificationCompat.Action.Builder(android.R.drawable.ic_menu_edit, replyLabel, replyIntent)
            .addRemoteInput(RemoteInput.Builder(TestReplyReceiver.KEY_REPLY).setLabel(replyLabel).build())
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            // Handled by a receiver, no phone UI; libpebble3 drops UI-showing actions.
            .setShowsUserInterface(false)
            .build()
        val notification = NotificationCompat.Builder(context, TEST_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.test_notification_title))
            .setContentText(context.getString(R.string.test_notification_body))
            .addAction(replyAction)
            .setAutoCancel(true)
            .build()
        nm.notify(TEST_NOTIFICATION_ID, notification)
    }

    companion object {
        const val TEST_CHANNEL_ID = "gravel_test"
        const val TEST_NOTIFICATION_ID = 2
    }
}

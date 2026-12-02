package com.lazydevs.gravel.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.lazydevs.gravel.R

/**
 * Receives the reply typed or dictated on the watch for the test notification and shows it, so
 * the user can confirm the whole dictation path from the phone.
 */
class TestReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_REPLY)?.toString().orEmpty()
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.cancel(AndroidNotificationsStatus.TEST_NOTIFICATION_ID)
        nm.notify(
            REPLY_NOTIFICATION_ID,
            NotificationCompat.Builder(context, AndroidNotificationsStatus.TEST_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setContentTitle(context.getString(R.string.test_notification_reply_received))
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .build(),
        )
    }

    companion object {
        const val ACTION = "com.lazydevs.gravel.TEST_REPLY"
        const val KEY_REPLY = "reply"
        private const val REPLY_NOTIFICATION_ID = 5
    }
}

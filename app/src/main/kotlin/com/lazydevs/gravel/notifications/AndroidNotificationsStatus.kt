package com.lazydevs.gravel.notifications

import android.app.NotificationManager
import android.companion.CompanionDeviceManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import io.rebble.libpebblecommon.notification.LibPebbleNotificationListener

class AndroidNotificationsStatus(private val context: Context) : NotificationsStatus {

    private val listener: ComponentName
        get() = LibPebbleNotificationListener.componentName(context)

    override val isAccessGranted: Boolean
        get() = context.getSystemService(NotificationManager::class.java)
            .isNotificationListenerAccessGranted(listener)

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
}

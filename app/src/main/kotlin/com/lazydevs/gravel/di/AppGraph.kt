package com.lazydevs.gravel.di

import android.content.Context
import com.lazydevs.gravel.core.GravelConnection
import com.lazydevs.gravel.notifications.AndroidNotificationsStatus
import com.lazydevs.gravel.notifications.NotificationsStatus

/**
 * Hand-rolled dependency graph. Gravel is small enough that a DI framework would cost more than it
 * saves; everything here is constructor-injected so each piece stays testable in isolation.
 * Interfaces (e.g. [NotificationsStatus]) sit between features so UI never touches platform APIs.
 */
class AppGraph(context: Context) {
    private val appContext = context.applicationContext

    val connection: GravelConnection = GravelConnection(appContext)
    val notificationsStatus: NotificationsStatus = AndroidNotificationsStatus(appContext)
}

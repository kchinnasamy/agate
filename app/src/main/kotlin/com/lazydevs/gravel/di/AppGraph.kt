package com.lazydevs.gravel.di

import android.content.Context
import com.lazydevs.gravel.calendar.AndroidCalendarAccess
import com.lazydevs.gravel.calendar.CalendarAccess
import com.lazydevs.gravel.core.GravelConnection
import com.lazydevs.gravel.notifications.AndroidNotificationsStatus
import com.lazydevs.gravel.notifications.NotificationsStatus
import io.rebble.libpebblecommon.connection.Calendar
import io.rebble.libpebblecommon.connection.LibPebble
import io.rebble.libpebblecommon.connection.NotificationApps

/**
 * Hand-rolled dependency graph. Gravel is small enough that a DI framework would cost more than it
 * saves; everything here is constructor-injected so each piece stays testable in isolation.
 * Interfaces (e.g. [NotificationsStatus]) sit between features so UI never touches platform APIs.
 */
class AppGraph(context: Context) {
    private val appContext = context.applicationContext

    val connection: GravelConnection = GravelConnection(appContext)
    val notificationsStatus: NotificationsStatus = AndroidNotificationsStatus(appContext)
    val calendarAccess: CalendarAccess = AndroidCalendarAccess(appContext, connection.lib)

    /** libpebble3's facade, narrowed to the capability each consumer needs (as microPebble binds them). */
    val libPebble: LibPebble get() = connection.lib
    val notificationApps: NotificationApps get() = connection.lib
    val calendar: Calendar get() = connection.lib
}

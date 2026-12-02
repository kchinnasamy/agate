package com.lazydevs.gravel.notifications

/**
 * Whether libpebble3's NotificationListenerService has been granted notification access, and a way
 * to ask for it. The grant is what turns on notification forwarding and, because Android ties
 * MediaSessionManager to the same grant, music control.
 */
interface NotificationsStatus {
    val isAccessGranted: Boolean

    /** Opens the system flow for granting access. Returns to the caller asynchronously. */
    fun requestAccess()
}

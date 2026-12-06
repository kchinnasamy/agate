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

    /**
     * Posts an ordinary notification from this app so the user can confirm the whole path:
     * system -> libpebble3 listener -> watch. Gravel is a normal user app, so libpebble3 does not
     * mute it by default the way it mutes system packages.
     */
    fun sendTestNotification()

    /** False where [sendTestNotification] cannot reach the watch (iOS); the button is hidden. */
    val canSendTest: Boolean get() = true

    /**
     * False where Gravel never sees the phone's notifications (iOS, where the iPhone sends them to
     * the watch itself); the options that act on them (sounds, pictures, app vibrations) are hidden.
     */
    val readsPhoneNotifications: Boolean get() = true
}

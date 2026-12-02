package com.lazydevs.gravel.notifications

import kotlinx.coroutines.flow.Flow

/** Global notification switches kept in libpebble3's config. */
data class NotificationPrefs(val sendNotifications: Boolean = true, val respectDoNotDisturb: Boolean = false, val skipProgress: Boolean = true)

/**
 * One installed app as the list shows it. [enabled] means not muted. [system] marks apps with no
 * launcher icon that ship with the OS; they are hidden by default because they rarely notify.
 */
data class AppRow(
    val packageName: String,
    val name: String,
    val enabled: Boolean,
    val notificationCount: Int,
    val system: Boolean = false,
    /** Epoch millis of the app's last notification, 0 if it never notified. */
    val lastNotified: Long = 0,
)

data class AppChannels(
    val packageName: String,
    val name: String,
    val enabled: Boolean,
    val allowDuplicates: Boolean,
    val sendImages: Boolean,
    val groups: List<ChannelGroupRow>,
)

data class ChannelGroupRow(val id: String, val name: String?, val channels: List<ChannelRow>)

data class ChannelRow(val id: String, val name: String, val enabled: Boolean, val count: Int)

/** Notification forwarding settings, free of library types so view models can be tested. */
interface NotificationSettings {
    val prefs: Flow<NotificationPrefs>
    val apps: Flow<List<AppRow>>

    /** Null while the app is unknown to libpebble3. */
    fun channels(packageName: String): Flow<AppChannels?>

    fun setSendNotifications(send: Boolean)
    fun setRespectDoNotDisturb(respect: Boolean)
    /** Keep download/upload progress bars off the watch. */
    fun setSkipProgress(skip: Boolean)
    fun setAppEnabled(packageName: String, enabled: Boolean)
    fun setChannelEnabled(packageName: String, channelId: String, enabled: Boolean)
    fun setAllowDuplicates(packageName: String, allow: Boolean)
    fun setSendImages(packageName: String, send: Boolean)
}

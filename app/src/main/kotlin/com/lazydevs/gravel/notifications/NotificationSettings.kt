package com.lazydevs.gravel.notifications

import kotlinx.coroutines.flow.Flow

/** Global notification switches kept in libpebble3's config. */
data class NotificationPrefs(
    val sendNotifications: Boolean = true,
    val respectDoNotDisturb: Boolean = false,
    val skipProgress: Boolean = true,
    /** Canned answers the watch offers when replying to a notification. */
    val quickReplies: List<String> = emptyList(),
    /** Silence the phone's notification sounds while a watch is connected. */
    val muteSoundsWhenConnected: Boolean = false,
    /** Send notification pictures to the watch (per-app switches can still turn them off). */
    val sendImages: Boolean = true,
    /** Vibrate the watch with each notification's own phone vibration pattern. */
    val androidVibePatterns: Boolean = false,
    /** Newly seen apps start enabled rather than muted. */
    val newAppsEnabled: Boolean = true,
    /** Replace notification text with hashes in the debug log. */
    val hideContentInLogs: Boolean = true,
)

enum class RuleField { Both, Title, Body }

/** Drops an app's notification when [pattern] is found in the chosen field. */
data class MuteRule(
    val id: Long = 0,
    val pattern: String,
    val field: RuleField = RuleField.Both,
    val regex: Boolean = false,
    val caseSensitive: Boolean = false,
)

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
    fun setQuickReplies(replies: List<String>)
    fun setMuteSoundsWhenConnected(mute: Boolean)
    fun setSendImages(send: Boolean)
    fun setAndroidVibePatterns(use: Boolean)
    fun setNewAppsEnabled(enabled: Boolean)
    fun setHideContentInLogs(hide: Boolean)

    fun rules(packageName: String): Flow<List<MuteRule>>
    fun addRule(packageName: String, rule: MuteRule)
    fun deleteRule(packageName: String, rule: MuteRule)
}

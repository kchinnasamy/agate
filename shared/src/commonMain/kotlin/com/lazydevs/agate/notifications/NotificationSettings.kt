package com.lazydevs.agate.notifications

import kotlinx.coroutines.CoroutineScope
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

/** How an app is muted: never, always, or on a weekly schedule the watch itself honours. */
enum class AppMute { Normal, Always, Weekdays, Weekends }

/** Why a notification did or did not reach the watch. */
enum class Decision { Sent, LocalOnly, GroupSummary, AppMuted, ChannelMuted, ContactMuted, Duplicate, ScreenOn, RuleFiltered, Empty, AppPaused }

data class RecentNotification(val timestamp: Long, val title: String?, val body: String?, val decision: Decision, val packageName: String = "")

data class IconOption(val code: String, val label: String)

data class ColorOption(val name: String, val label: String)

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
    val mute: AppMute = if (enabled) AppMute.Normal else AppMute.Always,
    /** Set while a temporary mute is running; epoch millis when it ends. */
    val mutedUntil: Long? = null,
    val vibePattern: String? = null,
    val color: String? = null,
    val icon: String? = null,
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

    fun setAppMute(packageName: String, mute: AppMute)
    /** Mute now and lift it again at [untilEpochMillis]; needs [startMuteExpiry] running. */
    fun muteAppUntil(packageName: String, untilEpochMillis: Long)
    fun setAppLook(packageName: String, vibePattern: String?, color: String?, icon: String?)
    fun recent(packageName: String, limit: Int = 30): Flow<List<RecentNotification>>

    /** The latest notifications from every app, newest first, whether or not they reached the watch. */
    fun recentAll(limit: Int = 200): Flow<List<RecentNotification>>
    val vibePatternNames: Flow<List<String>>
    val iconOptions: List<IconOption>
    val colorOptions: List<ColorOption>
    /** Lifts temporary mutes when their time is up; call once from the long-lived service. */
    fun startMuteExpiry(scope: CoroutineScope)
}

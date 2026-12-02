package com.lazydevs.gravel.notifications

import io.rebble.libpebblecommon.NotificationConfig
import io.rebble.libpebblecommon.connection.LibPebble
import io.rebble.libpebblecommon.connection.NotificationApps
import io.rebble.libpebblecommon.database.entity.MuteState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** The only place that maps libpebble3's notification entities to Gravel's rows. */
class LibPebbleNotificationSettings(
    private val notificationApps: NotificationApps,
    private val libPebble: LibPebble,
    /** True for OS components without a launcher icon; injected so this stays free of Android. */
    private val isSystemApp: (packageName: String) -> Boolean = { false },
) : NotificationSettings {

    override val prefs: Flow<NotificationPrefs> = libPebble.config.map {
        NotificationPrefs(
            sendNotifications = it.notificationConfig.sendNotifications,
            respectDoNotDisturb = it.notificationConfig.respectDoNotDisturb,
            skipProgress = it.notificationConfig.skipProgressNotifications,
        )
    }

    override val apps: Flow<List<AppRow>> = notificationApps.notificationApps().map { list ->
        list.map {
            AppRow(
                it.app.packageName, it.app.name, it.app.muteState != MuteState.Always, it.count,
                system = isSystemApp(it.app.packageName),
                lastNotified = it.app.lastNotified.instant.toEpochMilliseconds().coerceAtLeast(0),
            )
        }
    }

    override fun channels(packageName: String): Flow<AppChannels?> = combine(
        notificationApps.notificationApps(),
        notificationApps.notificationAppChannelCounts(packageName),
    ) { apps, counts ->
        val app = apps.firstOrNull { it.app.packageName == packageName }?.app ?: return@combine null
        val countById = counts.associate { it.channelId to it.count }
        AppChannels(
            packageName = packageName,
            name = app.name,
            enabled = app.muteState != MuteState.Always,
            allowDuplicates = app.allowDuplicates,
            sendImages = app.sendImages,
            groups = app.channelGroups.map { g ->
                ChannelGroupRow(g.id, g.name, g.channels.map { ChannelRow(it.id, it.name, it.muteState != MuteState.Always, countById[it.id] ?: 0) })
            },
        )
    }

    override fun setSendNotifications(send: Boolean) = updateConfig { copy(sendNotifications = send) }
    override fun setRespectDoNotDisturb(respect: Boolean) = updateConfig { copy(respectDoNotDisturb = respect) }
    override fun setSkipProgress(skip: Boolean) = updateConfig { copy(skipProgressNotifications = skip) }

    override fun setAppEnabled(packageName: String, enabled: Boolean) =
        notificationApps.updateNotificationAppMuteState(packageName, enabled.toMuteState())

    override fun setChannelEnabled(packageName: String, channelId: String, enabled: Boolean) =
        notificationApps.updateNotificationChannelMuteState(packageName, channelId, enabled.toMuteState())

    override fun setAllowDuplicates(packageName: String, allow: Boolean) =
        notificationApps.updateNotificationAppAllowDuplicates(packageName, allow)

    override fun setSendImages(packageName: String, send: Boolean) =
        notificationApps.updateNotificationAppSendImages(packageName, send)

    private fun Boolean.toMuteState() = if (this) MuteState.Never else MuteState.Always

    private inline fun updateConfig(change: NotificationConfig.() -> NotificationConfig) {
        val current = libPebble.config.value
        libPebble.updateConfig(current.copy(notificationConfig = current.notificationConfig.change()))
    }
}

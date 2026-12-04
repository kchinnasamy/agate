package com.lazydevs.gravel.ui.notificationapps

import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.notifications.AppMute
import com.lazydevs.gravel.notifications.MuteRule
import com.lazydevs.gravel.notifications.NotificationSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** One app's notification settings: on/off, per-channel on/off, duplicates, images. */
class AppDetailViewModel(
    private val packageName: String,
    private val settings: NotificationSettings,
) : ViewModel() {

    private val onlyNotified = MutableStateFlow(false)

    val state: StateFlow<AppDetailState> = combine(
        settings.channels(packageName), onlyNotified, settings.rules(packageName), settings.recent(packageName), settings.vibePatternNames,
    ) { app, notifiedOnly, rules, recent, patterns ->
        if (app == null) AppDetailState(loading = false, packageName = packageName, rules = rules, recent = recent)
        else AppDetailState(
            loading = false,
            packageName = packageName,
            name = app.name,
            enabled = app.enabled,
            allowDuplicates = app.allowDuplicates,
            sendImages = app.sendImages,
            onlyNotified = notifiedOnly,
            groups = app.groups,
            rules = rules,
            mute = app.mute,
            mutedUntil = app.mutedUntil,
            vibePattern = app.vibePattern,
            color = app.color,
            icon = app.icon,
            vibePatterns = patterns,
            icons = settings.iconOptions,
            colors = settings.colorOptions,
            recent = recent,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppDetailState(packageName = packageName))

    fun setEnabled(enabled: Boolean) = settings.setAppEnabled(packageName, enabled)
    fun setChannelEnabled(channelId: String, enabled: Boolean) = settings.setChannelEnabled(packageName, channelId, enabled)
    fun setAllowDuplicates(allow: Boolean) = settings.setAllowDuplicates(packageName, allow)
    fun setSendImages(send: Boolean) = settings.setSendImages(packageName, send)
    fun addRule(rule: MuteRule) = settings.addRule(packageName, rule)
    fun deleteRule(rule: MuteRule) = settings.deleteRule(packageName, rule)

    fun setOnlyNotified(value: Boolean) {
        onlyNotified.value = value
    }

    /** [MuteChoice.OneHour] and [MuteChoice.UntilTomorrow] are timed; the rest are plain states. */
    fun setMute(choice: MuteChoice, now: Long = Clock.System.now().toEpochMilliseconds()) = when (choice) {
        MuteChoice.Off -> settings.setAppMute(packageName, AppMute.Normal)
        MuteChoice.Always -> settings.setAppMute(packageName, AppMute.Always)
        MuteChoice.Weekdays -> settings.setAppMute(packageName, AppMute.Weekdays)
        MuteChoice.Weekends -> settings.setAppMute(packageName, AppMute.Weekends)
        MuteChoice.OneHour -> settings.muteAppUntil(packageName, now + 60 * 60 * 1000L)
        MuteChoice.UntilTomorrow -> settings.muteAppUntil(packageName, nextLocalMidnight(now))
    }

    fun setVibePattern(pattern: String?) = state.value.let { settings.setAppLook(packageName, pattern, it.color, it.icon) }
    fun setColor(color: String?) = state.value.let { settings.setAppLook(packageName, it.vibePattern, color, it.icon) }
    fun setIcon(icon: String?) = state.value.let { settings.setAppLook(packageName, it.vibePattern, it.color, icon) }
}

enum class MuteChoice { Off, OneHour, UntilTomorrow, Weekdays, Weekends, Always }

/** The first instant of the next local day. */
fun nextLocalMidnight(nowMillis: Long, zone: kotlinx.datetime.TimeZone = kotlinx.datetime.TimeZone.currentSystemDefault()): Long {
    val today = kotlin.time.Instant.fromEpochMilliseconds(nowMillis).toLocalDateTime(zone).date
    return today.plus(1, kotlinx.datetime.DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds()
}

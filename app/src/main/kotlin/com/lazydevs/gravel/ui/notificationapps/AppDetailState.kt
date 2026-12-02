package com.lazydevs.gravel.ui.notificationapps

import com.lazydevs.gravel.notifications.ChannelGroupRow
import com.lazydevs.gravel.notifications.MuteRule

data class AppDetailState(
    val loading: Boolean = true,
    val packageName: String = "",
    val name: String = "",
    val enabled: Boolean = true,
    val allowDuplicates: Boolean = false,
    val sendImages: Boolean = true,
    /** Show only channels that have produced a notification (the ones the user has actually seen). */
    val onlyNotified: Boolean = false,
    val groups: List<ChannelGroupRow> = emptyList(),
    val rules: List<MuteRule> = emptyList(),
) {
    val visibleGroups: List<ChannelGroupRow>
        get() = if (!onlyNotified) groups else groups
            .map { g -> g.copy(channels = g.channels.filter { it.count > 0 }) }
            .filter { it.channels.isNotEmpty() }
}

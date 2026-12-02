package com.lazydevs.gravel.ui.notificationapps

import com.lazydevs.gravel.notifications.ChannelGroupRow
import com.lazydevs.gravel.notifications.ChannelRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.R
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.SectionHeader
import com.lazydevs.gravel.ui.components.SwitchRow
import com.lazydevs.gravel.ui.theme.GravelTheme

@Composable
fun AppDetailScreen(
    state: AppDetailState,
    onBack: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onChannelEnabledChange: (channelId: String, enabled: Boolean) -> Unit,
    onAllowDuplicatesChange: (Boolean) -> Unit,
    onSendImagesChange: (Boolean) -> Unit,
    onOnlyNotifiedChange: (Boolean) -> Unit,
) {
    Scaffold(topBar = { GravelTopBar(state.name.ifBlank { state.packageName }, onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                SwitchRow(
                    headline = stringResource(R.string.app_detail_send_to_watch),
                    leading = { AppIcon(state.packageName, size = 40.dp) },
                    checked = state.enabled,
                    onCheckedChange = onEnabledChange,
                )
            }
            item { HorizontalDivider(Modifier.padding(horizontal = 16.dp)) }
            item {
                SwitchRow(stringResource(R.string.app_detail_allow_duplicates), state.allowDuplicates, onAllowDuplicatesChange, enabled = state.enabled)
            }
            item {
                SwitchRow(stringResource(R.string.app_detail_send_images), state.sendImages, onSendImagesChange, enabled = state.enabled)
            }
            if (state.groups.isNotEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        SectionHeader(stringResource(R.string.app_detail_channels), Modifier.weight(1f))
                        Text(stringResource(R.string.app_detail_only_notified), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = state.onlyNotified, onCheckedChange = onOnlyNotifiedChange, modifier = Modifier.padding(top = 12.dp))
                    }
                }
                state.visibleGroups.forEach { group ->
                    if (state.visibleGroups.size > 1) {
                        item(key = "group:${group.id}") {
                            Text(
                                group.name ?: stringResource(R.string.app_detail_default_group),
                                Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(group.channels.size, key = { "ch:${group.id}:${group.channels[it].id}" }) { i ->
                        val ch = group.channels[i]
                        SwitchRow(
                            headline = ch.name,
                            supporting = if (ch.count > 0) pluralStringResource(R.plurals.notification_apps_recent_count, ch.count, ch.count) else null,
                            checked = ch.enabled,
                            enabled = state.enabled,
                            onCheckedChange = { onChannelEnabledChange(ch.id, it) },
                        )
                    }
                }
                if (state.visibleGroups.isEmpty()) {
                    item { Hint(stringResource(R.string.app_detail_no_notified_channels)) }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AppDetailScreenPreview() = GravelTheme {
    AppDetailScreen(
        state = AppDetailState(
            loading = false, packageName = "com.example.chat", name = "Chat",
            groups = listOf(
                ChannelGroupRow("g1", "Messages", listOf(ChannelRow("c1", "Direct messages", true, 4), ChannelRow("c2", "Groups", false, 0))),
                ChannelGroupRow("g2", null, listOf(ChannelRow("c3", "Promotions", false, 0))),
            ),
        ),
        onBack = {}, onEnabledChange = {}, onChannelEnabledChange = { _, _ -> },
        onAllowDuplicatesChange = {}, onSendImagesChange = {}, onOnlyNotifiedChange = {},
    )
}

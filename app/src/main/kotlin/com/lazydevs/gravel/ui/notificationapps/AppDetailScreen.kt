package com.lazydevs.gravel.ui.notificationapps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.R
import com.lazydevs.gravel.notifications.ChannelGroupRow
import com.lazydevs.gravel.notifications.ChannelRow
import com.lazydevs.gravel.ui.theme.GravelTheme

@OptIn(ExperimentalMaterial3Api::class)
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.name.ifBlank { state.packageName }) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    AppIcon(state.packageName, size = 48.dp)
                    Text(stringResource(R.string.app_detail_send_to_watch), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = state.enabled, onCheckedChange = onEnabledChange)
                }
            }
            item {
                SwitchRow(stringResource(R.string.app_detail_allow_duplicates), state.allowDuplicates, state.enabled, onAllowDuplicatesChange)
            }
            item {
                SwitchRow(stringResource(R.string.app_detail_send_images), state.sendImages, state.enabled, onSendImagesChange)
            }
            if (state.groups.isNotEmpty()) {
                item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.app_detail_channels), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.app_detail_only_notified), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = state.onlyNotified, onCheckedChange = onOnlyNotifiedChange)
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
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(ch.name, style = MaterialTheme.typography.bodyLarge)
                                if (ch.count > 0) {
                                    Text(
                                        pluralStringResource(R.plurals.notification_apps_recent_count, ch.count, ch.count),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(checked = ch.enabled, enabled = state.enabled, onCheckedChange = { onChannelEnabledChange(ch.id, it) })
                        }
                    }
                }
                if (state.visibleGroups.isEmpty()) {
                    item {
                        Text(stringResource(R.string.app_detail_no_notified_channels), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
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

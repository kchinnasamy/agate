package com.lazydevs.agate.ui.notificationapps

import com.lazydevs.agate.notifications.AppRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Downloading
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Contacts
import com.lazydevs.agate.ui.components.NavRow
import com.lazydevs.agate.res.*
import com.lazydevs.agate.ui.components.AgateTopBar
import com.lazydevs.agate.ui.components.Hint
import com.lazydevs.agate.ui.components.SectionHeader
import com.lazydevs.agate.ui.components.SettingRow
import com.lazydevs.agate.ui.components.SwitchRow
import com.lazydevs.agate.ui.theme.AgateTheme

@Composable
fun NotificationAppsScreen(
    state: NotificationAppsState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSendNotificationsChange: (Boolean) -> Unit,
    onRespectDoNotDisturbChange: (Boolean) -> Unit,
    onSkipProgressChange: (Boolean) -> Unit = {},
    onAppEnabledChange: (packageName: String, enabled: Boolean) -> Unit,
    onAppClick: (packageName: String) -> Unit,
    onShowSystemChange: (Boolean) -> Unit = {},
    onSortChange: (AppSort) -> Unit = {},
    onOpenOptions: () -> Unit = {},
    /** Null hides the Contacts row. */
    onOpenContacts: (() -> Unit)? = {},
    onOpenRecent: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            AgateTopBar(stringResource(Res.string.notification_apps_title), onBack) {
                SortMenu(state.sort, onSortChange)
            }
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                SwitchRow(
                    headline = stringResource(Res.string.notification_apps_send_all),
                    icon = Icons.Outlined.NotificationsActive,
                    checked = state.sendNotifications,
                    onCheckedChange = onSendNotificationsChange,
                )
            }
            item {
                SwitchRow(
                    headline = stringResource(Res.string.notification_apps_respect_dnd),
                    icon = Icons.Outlined.DoNotDisturbOn,
                    checked = state.respectDoNotDisturb,
                    onCheckedChange = onRespectDoNotDisturbChange,
                )
            }
            item {
                SwitchRow(
                    headline = stringResource(Res.string.notification_apps_skip_progress),
                    supporting = stringResource(Res.string.notification_apps_skip_progress_hint),
                    icon = Icons.Outlined.Downloading,
                    checked = state.skipProgress,
                    onCheckedChange = onSkipProgressChange,
                )
            }
            item {
                NavRow(stringResource(Res.string.recent_notifications_title), onOpenRecent, icon = Icons.Outlined.History,
                    supporting = stringResource(Res.string.recent_notifications_row_hint))
            }
            item {
                NavRow(stringResource(Res.string.notification_options_title), onOpenOptions, icon = Icons.Outlined.Tune,
                    supporting = stringResource(Res.string.notification_options_summary))
            }
            if (onOpenContacts != null) item {
                NavRow(stringResource(Res.string.contacts_title), onOpenContacts, icon = Icons.Outlined.Contacts,
                    supporting = stringResource(Res.string.contacts_summary))
            }
            item { SectionHeader(stringResource(Res.string.notification_apps_section_apps)) }
            item {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    shape = CircleShape,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text(stringResource(Res.string.notification_apps_search)) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            if (state.hiddenSystemCount > 0 || state.showSystem) {
                item {
                    FilterChip(
                        selected = state.showSystem,
                        onClick = { onShowSystemChange(!state.showSystem) },
                        label = {
                            Text(
                                if (state.showSystem) stringResource(Res.string.notification_apps_showing_system)
                                else pluralStringResource(Res.plurals.notification_apps_show_system, state.hiddenSystemCount, state.hiddenSystemCount),
                            )
                        },
                        leadingIcon = if (state.showSystem) ({ Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(18.dp)) }) else null,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            if (state.loading) {
                item {
                    Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
                }
            } else if (state.apps.isEmpty()) {
                item { Hint(stringResource(Res.string.notification_apps_empty)) }
            }
            items(state.filteredApps, key = { it.packageName }) { app ->
                SettingRow(
                    headline = app.name,
                    supporting = if (app.notificationCount > 0) {
                        pluralStringResource(Res.plurals.notification_apps_recent_count, app.notificationCount, app.notificationCount)
                    } else null,
                    leading = { AppIcon(app.packageName) },
                    onClick = { onAppClick(app.packageName) },
                    trailing = {
                        Switch(checked = app.enabled, onCheckedChange = { onAppEnabledChange(app.packageName, it) }, enabled = state.sendNotifications)
                    },
                )
            }
        }
    }
}

@Composable
private fun SortMenu(current: AppSort, onSortChange: (AppSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = stringResource(Res.string.sort_by))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Text(stringResource(Res.string.sort_by), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AppSort.entries.forEach { s ->
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                when (s) {
                                    AppSort.Name -> Res.string.sort_name
                                    AppSort.Count -> Res.string.sort_count
                                    AppSort.Recent -> Res.string.sort_recent
                                },
                            ),
                        )
                    },
                    leadingIcon = { RadioButton(selected = s == current, onClick = null) },
                    onClick = { open = false; onSortChange(s) },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NotificationAppsScreenPreview() = AgateTheme {
    NotificationAppsScreen(
        state = NotificationAppsState(
            loading = false,
            apps = listOf(
                AppRow("com.example.chat", "Chat", enabled = true, notificationCount = 12),
                AppRow("com.example.mail", "Mail", enabled = false, notificationCount = 0),
            ),
        ),
        onBack = {}, onQueryChange = {}, onSendNotificationsChange = {},
        onRespectDoNotDisturbChange = {}, onAppEnabledChange = { _, _ -> }, onAppClick = {},
    )
}

package com.lazydevs.gravel.ui.notificationapps

import com.lazydevs.gravel.notifications.AppRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.R
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.SectionHeader
import com.lazydevs.gravel.ui.components.SettingRow
import com.lazydevs.gravel.ui.components.SwitchRow
import com.lazydevs.gravel.ui.theme.GravelTheme

@Composable
fun NotificationAppsScreen(
    state: NotificationAppsState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSendNotificationsChange: (Boolean) -> Unit,
    onRespectDoNotDisturbChange: (Boolean) -> Unit,
    onAppEnabledChange: (packageName: String, enabled: Boolean) -> Unit,
    onAppClick: (packageName: String) -> Unit,
) {
    Scaffold(topBar = { GravelTopBar(stringResource(R.string.notification_apps_title), onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                SwitchRow(
                    headline = stringResource(R.string.notification_apps_send_all),
                    icon = Icons.Outlined.NotificationsActive,
                    checked = state.sendNotifications,
                    onCheckedChange = onSendNotificationsChange,
                )
            }
            item {
                SwitchRow(
                    headline = stringResource(R.string.notification_apps_respect_dnd),
                    icon = Icons.Outlined.DoNotDisturbOn,
                    checked = state.respectDoNotDisturb,
                    onCheckedChange = onRespectDoNotDisturbChange,
                )
            }
            item { SectionHeader(stringResource(R.string.notification_apps_section_apps)) }
            item {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    shape = CircleShape,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text(stringResource(R.string.notification_apps_search)) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            if (state.loading) {
                item {
                    Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
                }
            } else if (state.apps.isEmpty()) {
                item { Hint(stringResource(R.string.notification_apps_empty)) }
            }
            items(state.filteredApps, key = { it.packageName }) { app ->
                SettingRow(
                    headline = app.name,
                    supporting = if (app.notificationCount > 0) {
                        pluralStringResource(R.plurals.notification_apps_recent_count, app.notificationCount, app.notificationCount)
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

@Preview(showBackground = true)
@Composable
private fun NotificationAppsScreenPreview() = GravelTheme {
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

package com.lazydevs.gravel.ui.notificationapps

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.R
import com.lazydevs.gravel.notifications.AppRow
import com.lazydevs.gravel.ui.theme.GravelTheme

@OptIn(ExperimentalMaterial3Api::class)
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.notification_apps_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            item {
                SwitchRow(
                    title = stringResource(R.string.notification_apps_send_all),
                    checked = state.sendNotifications,
                    onCheckedChange = onSendNotificationsChange,
                )
            }
            item {
                SwitchRow(
                    title = stringResource(R.string.notification_apps_respect_dnd),
                    checked = state.respectDoNotDisturb,
                    onCheckedChange = onRespectDoNotDisturbChange,
                )
            }
            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.notification_apps_search)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            if (state.loading) {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) { CircularProgressIndicator() }
                }
            } else if (state.apps.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.notification_apps_empty),
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(state.filteredApps, key = { it.packageName }) { app ->
                AppRowItem(
                    app = app,
                    enabledOverall = state.sendNotifications,
                    onEnabledChange = { onAppEnabledChange(app.packageName, it) },
                    onClick = { onAppClick(app.packageName) },
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AppRowItem(app: AppRow, enabledOverall: Boolean, onEnabledChange: (Boolean) -> Unit, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AppIcon(app.packageName)
        Column(Modifier.weight(1f)) {
            Text(app.name, style = MaterialTheme.typography.bodyLarge)
            if (app.notificationCount > 0) {
                Text(
                    pluralStringResource(R.plurals.notification_apps_recent_count, app.notificationCount, app.notificationCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = app.enabled, onCheckedChange = onEnabledChange, enabled = enabledOverall)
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

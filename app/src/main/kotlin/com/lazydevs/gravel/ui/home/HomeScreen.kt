package com.lazydevs.gravel.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import com.lazydevs.gravel.ui.theme.GravelTheme

/** Stateless screen: renders [HomeState], reports intents via callbacks. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeState,
    onManageWatches: () -> Unit,
    onManageApps: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onGrantNotifications: () -> Unit,
    onManageNotifications: () -> Unit,
    onSendTestNotification: () -> Unit,
    onGrantCalendar: () -> Unit,
    onManageCalendar: () -> Unit,
    onEnableDictation: () -> Unit,
    onGrantCalls: () -> Unit,
) {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.home_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            WatchCard(state.watch, onManageWatches)
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.home_apps_title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.home_apps_description), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(12.dp))
                    OutlinedButton(onClick = onManageApps) { Text(stringResource(R.string.action_manage)) }
                }
            }
            Text(stringResource(R.string.home_section_phone_access), style = MaterialTheme.typography.titleMedium)
            CapabilityRow(
                title = stringResource(R.string.capability_notifications_title),
                description = stringResource(R.string.capability_notifications_description),
                granted = state.notificationsGranted,
                onGrant = onGrantNotifications,
                grantedActions = listOf(
                    stringResource(R.string.action_manage) to onManageNotifications,
                    stringResource(R.string.action_send_test) to onSendTestNotification,
                ),
            )
            CapabilityRow(
                title = stringResource(R.string.capability_calendar_title),
                description = stringResource(R.string.capability_calendar_description),
                granted = state.calendarGranted,
                onGrant = onGrantCalendar,
                grantedActions = listOf(stringResource(R.string.action_manage) to onManageCalendar),
            )
            CapabilityRow(
                title = stringResource(R.string.capability_calls_title),
                description = stringResource(R.string.capability_calls_description),
                granted = state.callsGranted,
                onGrant = onGrantCalls,
            )
            CapabilityRow(
                title = stringResource(R.string.capability_dictation_title),
                description = stringResource(R.string.capability_dictation_description),
                granted = state.dictationActive,
                grantedText = stringResource(R.string.capability_dictation_active),
                grantLabel = stringResource(R.string.action_enable),
                onGrant = onEnableDictation,
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.home_developer_title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.home_developer_description), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(12.dp))
                    OutlinedButton(onClick = onOpenDeveloper) { Text(stringResource(R.string.action_open)) }
                }
            }
        }
    }
}

@Composable
private fun WatchCard(status: WatchStatus, onManage: () -> Unit) {
    val text = when (status) {
        WatchStatus.None -> stringResource(R.string.watch_none)
        is WatchStatus.Paired -> pluralStringResource(R.plurals.watch_paired_disconnected, status.count, status.count)
        WatchStatus.Connecting -> stringResource(R.string.watch_connecting)
        is WatchStatus.Connected -> stringResource(R.string.watch_connected, status.names.joinToString())
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.watch_card_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            if (status is WatchStatus.None) {
                Button(onClick = onManage) { Text(stringResource(R.string.action_pair_watch)) }
            } else {
                OutlinedButton(onClick = onManage) { Text(stringResource(R.string.action_manage)) }
            }
        }
    }
}

@Composable
private fun CapabilityRow(
    title: String,
    description: String,
    granted: Boolean,
    onGrant: () -> Unit,
    grantedText: String = stringResource(R.string.capability_granted),
    grantLabel: String = stringResource(R.string.action_grant),
    /** Secondary actions offered once the capability is granted (label to handler). */
    grantedActions: List<Pair<String, () -> Unit>> = emptyList(),
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (granted) grantedText else description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!granted) {
                    Spacer(Modifier.width(12.dp))
                    Button(onClick = onGrant) { Text(grantLabel) }
                }
            }
            if (granted && grantedActions.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    grantedActions.forEach { (label, action) ->
                        OutlinedButton(onClick = action) { Text(label) }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreviewConnected() = GravelTheme {
    HomeScreen(
        state = HomeState(WatchStatus.Connected(listOf("Pebble 7DA1")), notificationsGranted = true),
        onManageWatches = {}, onManageApps = {}, onOpenDeveloper = {}, onGrantNotifications = {}, onManageNotifications = {}, onSendTestNotification = {},
        onGrantCalendar = {}, onManageCalendar = {}, onEnableDictation = {}, onGrantCalls = {},
    )
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreviewSearching() = GravelTheme {
    HomeScreen(
        state = HomeState(), onManageWatches = {}, onManageApps = {}, onOpenDeveloper = {}, onGrantNotifications = {}, onManageNotifications = {},
        onSendTestNotification = {}, onGrantCalendar = {}, onManageCalendar = {}, onEnableDictation = {},
        onGrantCalls = {},
    )
}

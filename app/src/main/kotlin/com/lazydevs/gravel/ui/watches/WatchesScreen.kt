package com.lazydevs.gravel.ui.watches

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.R
import com.lazydevs.gravel.core.WatchSummary
import com.lazydevs.gravel.core.WatchLink
import com.lazydevs.gravel.ui.theme.GravelTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchesScreen(
    state: WatchesState,
    onBack: () -> Unit,
    onToggleScan: () -> Unit,
    onConnect: (id: String) -> Unit,
    onDisconnect: (id: String) -> Unit,
    onForget: (id: String) -> Unit,
    onPair: (id: String) -> Unit,
    onSettings: () -> Unit = {},
    onFirmware: () -> Unit = {},
) {
    var forgetTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val forgetRow = state.known.firstOrNull { it.id == forgetTarget }
    if (forgetRow != null) {
        AlertDialog(
            onDismissRequest = { forgetTarget = null },
            title = { Text(stringResource(R.string.watches_forget_title, forgetRow.name)) },
            text = { Text(stringResource(R.string.watches_forget_text)) },
            confirmButton = {
                TextButton(onClick = { onForget(forgetRow.id); forgetTarget = null }) { Text(stringResource(R.string.action_forget)) }
            },
            dismissButton = { TextButton(onClick = { forgetTarget = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.watches_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            if (!state.bluetoothOn) {
                item { Text(stringResource(R.string.watches_bluetooth_off), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }
            }
            item { SectionTitle(stringResource(R.string.watches_paired)) }
            if (state.known.isEmpty()) {
                item { Text(stringResource(R.string.watches_none_paired), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(state.known.size, key = { "known:${state.known[it].id}" }) { i ->
                val w = state.known[i]
                Column {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(w.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            when (w.link) {
                                WatchLink.Connected -> stringResource(R.string.watches_state_connected, w.firmware.orEmpty())
                                WatchLink.Connecting -> stringResource(R.string.watches_state_connecting)
                                WatchLink.Disconnected -> w.failure?.let { stringResource(R.string.watches_state_failed, it) }
                                    ?: stringResource(R.string.watches_state_disconnected)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = { forgetTarget = w.id }) { Text(stringResource(R.string.action_forget)) }
                    when (w.link) {
                        WatchLink.Disconnected -> Button(onClick = { onConnect(w.id) }) { Text(stringResource(R.string.action_connect)) }
                        else -> OutlinedButton(onClick = { onDisconnect(w.id) }) { Text(stringResource(R.string.action_disconnect)) }
                    }
                }
                if (w.link == WatchLink.Connected) {
                    Row(Modifier.padding(start = 8.dp, end = 16.dp, bottom = 4.dp)) {
                        TextButton(onClick = onSettings) { Text(stringResource(R.string.action_watch_settings)) }
                        TextButton(onClick = onFirmware) { Text(stringResource(R.string.action_firmware)) }
                    }
                }
                }
            }
            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.watches_nearby), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    if (state.scanning) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                    }
                    OutlinedButton(onClick = onToggleScan, enabled = state.bluetoothOn) {
                        Text(stringResource(if (state.scanning) R.string.action_stop_scan else R.string.action_scan))
                    }
                }
            }
            if (state.nearby.isEmpty()) {
                item {
                    Text(
                        stringResource(if (state.scanning) R.string.watches_scanning_hint else R.string.watches_nearby_empty),
                        Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(state.nearby.size, key = { "nearby:${state.nearby[it].id}" }) { i ->
                val w = state.nearby[i]
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(w.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    if (w.link == WatchLink.Connecting) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        OutlinedButton(onClick = { onDisconnect(w.id) }) { Text(stringResource(R.string.action_cancel)) }
                    } else {
                        Button(onClick = { onPair(w.id) }) { Text(stringResource(R.string.action_pair)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium)
}

@Preview(showBackground = true)
@Composable
private fun WatchesScreenPreview() = GravelTheme {
    WatchesScreen(
        state = WatchesState(
            scanning = true,
            known = listOf(WatchSummary("a", "Pebble 7DA1", paired = true, link = WatchLink.Connected, firmware = "v4.46.0")),
            nearby = listOf(WatchSummary("b", "Pebble 1234", paired = false, link = WatchLink.Disconnected)),
        ),
        onBack = {}, onToggleScan = {}, onConnect = {}, onDisconnect = {}, onForget = {}, onPair = {},
    )
}

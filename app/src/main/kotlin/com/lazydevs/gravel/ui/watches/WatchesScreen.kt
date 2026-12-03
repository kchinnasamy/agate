package com.lazydevs.gravel.ui.watches

import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material.icons.outlined.BluetoothSearching
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.R
import com.lazydevs.gravel.core.WatchLink
import com.lazydevs.gravel.core.WatchSummary
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.NavRow
import com.lazydevs.gravel.ui.components.ScreenPadding
import com.lazydevs.gravel.ui.components.SectionHeader
import com.lazydevs.gravel.ui.components.SettingRow
import com.lazydevs.gravel.ui.theme.GravelTheme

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
    Scaffold(topBar = { GravelTopBar(stringResource(R.string.watches_title), onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = ScreenPadding) {
            if (!state.bluetoothOn) {
                item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        SettingRow(headline = stringResource(R.string.watches_bluetooth_off), icon = Icons.Outlined.BluetoothDisabled)
                    }
                }
            }
            item { SectionHeader(stringResource(R.string.watches_paired)) }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column {
                        if (state.known.isEmpty()) Hint(stringResource(R.string.watches_none_paired))
                        state.known.forEachIndexed { i, w ->
                            if (i > 0) HorizontalDivider()
                            KnownWatchRow(w, onConnect, onDisconnect, onForget = { forgetTarget = w.id })
                            if (w.link == WatchLink.Connected) {
                                NavRow(stringResource(R.string.action_watch_settings), onSettings, icon = Icons.Outlined.Tune)
                                NavRow(
                                    stringResource(R.string.action_firmware), onFirmware, icon = Icons.Outlined.SystemUpdate,
                                    supporting = w.firmware?.let { stringResource(R.string.firmware_current, it) },
                                )
                            }
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader(stringResource(R.string.watches_nearby), Modifier.weight(1f))
                    if (state.scanning) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                    }
                    TextButton(onClick = onToggleScan, enabled = state.bluetoothOn, modifier = Modifier.padding(top = 12.dp)) {
                        Text(stringResource(if (state.scanning) R.string.action_stop_scan else R.string.action_scan))
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column {
                        if (state.nearby.isEmpty()) {
                            Hint(stringResource(if (state.scanning) R.string.watches_scanning_hint else R.string.watches_nearby_empty))
                        }
                        state.nearby.forEachIndexed { i, w ->
                            if (i > 0) HorizontalDivider()
                            SettingRow(
                                headline = w.name,
                                icon = Icons.Outlined.BluetoothSearching,
                                trailing = {
                                    if (w.link == WatchLink.Connecting) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                            Spacer(Modifier.width(12.dp))
                                            OutlinedButton(onClick = { onDisconnect(w.id) }) { Text(stringResource(R.string.action_cancel)) }
                                        }
                                    } else {
                                        FilledTonalButton(onClick = { onPair(w.id) }) { Text(stringResource(R.string.action_pair)) }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KnownWatchRow(w: WatchSummary, onConnect: (String) -> Unit, onDisconnect: (String) -> Unit, onForget: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val pairingLost = w.link == WatchLink.Disconnected && w.pairingLost
    Column {
    SettingRow(
        headline = w.name,
        supporting = when {
            pairingLost -> stringResource(R.string.watches_state_pairing_lost)
            w.link == WatchLink.Connected -> stringResource(R.string.watches_state_connected, w.firmware.orEmpty())
            w.link == WatchLink.Connecting -> stringResource(R.string.watches_state_connecting)
            else -> w.failure?.let { stringResource(R.string.watches_state_failed, it) }
                ?: stringResource(R.string.watches_state_disconnected)
        },
        icon = Icons.Outlined.Watch,
        onClick = if (w.link == WatchLink.Disconnected) ({ onConnect(w.id) }) else null,
        trailing = {
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (w.link == WatchLink.Disconnected) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_connect)) },
                            leadingIcon = { Icon(Icons.Outlined.Bluetooth, contentDescription = null) },
                            onClick = { menu = false; onConnect(w.id) },
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_disconnect)) },
                            leadingIcon = { Icon(Icons.Outlined.BluetoothDisabled, contentDescription = null) },
                            onClick = { menu = false; onDisconnect(w.id) },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_forget)) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                        onClick = { menu = false; onForget() },
                    )
                }
            }
        },
    )
    if (pairingLost) {
        Row(Modifier.padding(start = 56.dp, end = 16.dp, bottom = 12.dp)) {
            FilledTonalButton(onClick = onForget) { Text(stringResource(R.string.action_forget_repair)) }
        }
    }
    }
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

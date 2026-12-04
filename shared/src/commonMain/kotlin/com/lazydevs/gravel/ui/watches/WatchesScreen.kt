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
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import com.lazydevs.gravel.res.*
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
    onRename: (id: String, nickname: String?) -> Unit = { _, _ -> },
    onScreenshot: (id: String) -> Unit = {},
    messages: Flow<WatchesMessage> = emptyFlow(),
    onOpenBluetoothSettings: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    val failedText = stringResource(Res.string.watches_screenshot_failed)
    LaunchedEffect(messages) {
        messages.collect { m ->
            snackbar.showSnackbar(when (m) { is WatchesMessage.ScreenshotSaved -> getString(Res.string.watches_screenshot_saved, m.path); WatchesMessage.ScreenshotFailed -> failedText })
        }
    }
    var renameTarget by rememberSaveable { mutableStateOf<String?>(null) }
    state.known.firstOrNull { it.id == renameTarget }?.let { row ->
        RenameDialog(row, onSave = { onRename(row.id, it); renameTarget = null }) { renameTarget = null }
    }
    var forgetTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val forgetRow = state.known.firstOrNull { it.id == forgetTarget }
    if (forgetRow != null) {
        AlertDialog(
            onDismissRequest = { forgetTarget = null },
            title = { Text(stringResource(Res.string.watches_forget_title, forgetRow.name)) },
            text = { Text(stringResource(Res.string.watches_forget_text)) },
            confirmButton = {
                TextButton(onClick = { onForget(forgetRow.id); forgetTarget = null }) { Text(stringResource(Res.string.action_forget)) }
            },
            dismissButton = { TextButton(onClick = { forgetTarget = null }) { Text(stringResource(Res.string.action_cancel)) } },
        )
    }
    Scaffold(topBar = { GravelTopBar(stringResource(Res.string.watches_title), onBack) }, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = ScreenPadding) {
            if (!state.bluetoothOn) {
                item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        SettingRow(headline = stringResource(Res.string.watches_bluetooth_off), icon = Icons.Outlined.BluetoothDisabled)
                    }
                }
            }
            val struggling = state.known.firstOrNull { it.failures >= 3 && !it.pairingLost && it.link != WatchLink.Connected }
            if (struggling != null) {
                item {
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(stringResource(Res.string.watches_trouble_title, struggling.name), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(Res.string.watches_trouble_body), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                            FilledTonalButton(
                                onClick = onOpenBluetoothSettings,
                                modifier = Modifier.padding(top = 8.dp),
                            ) { Text(stringResource(Res.string.watches_open_bluetooth_settings)) }
                        }
                    }
                }
            }
            item { SectionHeader(stringResource(Res.string.watches_paired)) }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column {
                        if (state.known.isEmpty()) Hint(stringResource(Res.string.watches_none_paired))
                        state.known.forEachIndexed { i, w ->
                            if (i > 0) HorizontalDivider()
                            KnownWatchRow(w, onConnect, onDisconnect, onForget = { forgetTarget = w.id }, onRename = { renameTarget = w.id }, onScreenshot = { onScreenshot(w.id) })
                            if (w.link == WatchLink.Connected) {
                                NavRow(stringResource(Res.string.action_watch_settings), onSettings, icon = Icons.Outlined.Tune)
                                NavRow(
                                    stringResource(Res.string.action_firmware), onFirmware, icon = Icons.Outlined.SystemUpdate,
                                    supporting = w.firmware?.let { stringResource(Res.string.firmware_current, it) },
                                )
                            }
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader(stringResource(Res.string.watches_nearby), Modifier.weight(1f))
                    if (state.scanning) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                    }
                    TextButton(onClick = onToggleScan, enabled = state.bluetoothOn, modifier = Modifier.padding(top = 12.dp)) {
                        Text(stringResource(if (state.scanning) Res.string.action_stop_scan else Res.string.action_scan))
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column {
                        if (state.nearby.isEmpty()) {
                            Hint(stringResource(if (state.scanning) Res.string.watches_scanning_hint else Res.string.watches_nearby_empty))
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
                                            OutlinedButton(onClick = { onDisconnect(w.id) }) { Text(stringResource(Res.string.action_cancel)) }
                                        }
                                    } else {
                                        FilledTonalButton(onClick = { onPair(w.id) }) { Text(stringResource(Res.string.action_pair)) }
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
private fun KnownWatchRow(w: WatchSummary, onConnect: (String) -> Unit, onDisconnect: (String) -> Unit, onForget: () -> Unit, onRename: () -> Unit = {}, onScreenshot: () -> Unit = {}) {
    var menu by remember { mutableStateOf(false) }
    val pairingLost = w.link == WatchLink.Disconnected && w.pairingLost
    Column {
    SettingRow(
        headline = w.name,
        supporting = when {
            pairingLost -> stringResource(Res.string.watches_state_pairing_lost)
            w.link == WatchLink.Connected -> stringResource(Res.string.watches_state_connected, w.firmware.orEmpty())
            w.link == WatchLink.Connecting -> stringResource(Res.string.watches_state_connecting)
            else -> w.failure?.let { stringResource(Res.string.watches_state_failed, it) }
                ?: stringResource(Res.string.watches_state_disconnected)
        },
        icon = Icons.Outlined.Watch,
        onClick = if (w.link == WatchLink.Disconnected) ({ onConnect(w.id) }) else null,
        trailing = {
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(Res.string.action_more))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (w.link == WatchLink.Disconnected) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.action_connect)) },
                            leadingIcon = { Icon(Icons.Outlined.Bluetooth, contentDescription = null) },
                            onClick = { menu = false; onConnect(w.id) },
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.action_disconnect)) },
                            leadingIcon = { Icon(Icons.Outlined.BluetoothDisabled, contentDescription = null) },
                            onClick = { menu = false; onDisconnect(w.id) },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.action_rename)) },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = { menu = false; onRename() },
                    )
                    if (w.link == WatchLink.Connected) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.action_screenshot)) },
                            leadingIcon = { Icon(Icons.Outlined.PhotoCamera, contentDescription = null) },
                            onClick = { menu = false; onScreenshot() },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.action_forget)) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                        onClick = { menu = false; onForget() },
                    )
                }
            }
        },
    )
    if (pairingLost) {
        Row(Modifier.padding(start = 56.dp, end = 16.dp, bottom = 12.dp)) {
            FilledTonalButton(onClick = onForget) { Text(stringResource(Res.string.action_forget_repair)) }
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


@Composable
private fun RenameDialog(row: WatchSummary, onSave: (String?) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(row.nickname.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.watches_rename_title)) },
        text = {
            OutlinedTextField(
                value = text, onValueChange = { text = it }, singleLine = true,
                label = { Text(stringResource(Res.string.watches_rename_hint, row.name)) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onSave(text.trim().ifEmpty { null }) }) { Text(stringResource(Res.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

package com.lazydevs.gravel.ui.firmware

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.size
import com.lazydevs.gravel.firmware.UpdateCheck
import com.lazydevs.gravel.res.*
import com.lazydevs.gravel.firmware.FwStatus
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.SettingRow

@Composable
fun FirmwareScreen(
    state: FirmwareUiState,
    onBack: () -> Unit,
    onPickFile: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onMessageShown: () -> Unit,
    onCheckForUpdate: () -> Unit = {},
    onInstallUpdate: () -> Unit = {},
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); onMessageShown() } }
    state.pending?.let { file ->
        AlertDialog(
            onDismissRequest = onCancel,
            title = { Text(stringResource(Res.string.firmware_confirm_title, file.name)) },
            text = { Text(stringResource(Res.string.firmware_confirm_text, state.firmware.watchName.orEmpty())) },
            confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.action_install)) } },
            dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(Res.string.action_cancel)) } },
        )
    }
    val fw = state.firmware
    val busy = fw.status is FwStatus.Starting || fw.status is FwStatus.InProgress || fw.status is FwStatus.WaitingForReboot
    if (state.pendingUpdate) {
        val version = (fw.update as? UpdateCheck.Available)?.version.orEmpty()
        AlertDialog(
            onDismissRequest = onCancel,
            title = { Text(stringResource(Res.string.firmware_confirm_title, version)) },
            text = { Text(stringResource(Res.string.firmware_confirm_text, fw.watchName.orEmpty())) },
            confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.action_install)) } },
            dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(Res.string.action_cancel)) } },
        )
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { GravelTopBar(stringResource(Res.string.firmware_title), onBack) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (!fw.connected) {
                Hint(stringResource(Res.string.firmware_no_watch))
                return@Column
            }
            Card(Modifier.fillMaxWidth()) {
                Column {
                    SettingRow(
                        headline = fw.watchName.orEmpty(),
                        supporting = if (fw.inRecovery) stringResource(Res.string.firmware_in_recovery, fw.version.orEmpty())
                        else stringResource(Res.string.firmware_current, fw.version.orEmpty()),
                        icon = Icons.Outlined.Watch,
                    )
                    val statusText: Pair<String, Boolean>? = when (val s = fw.status) {
                        is FwStatus.Idle -> s.lastFailure?.let { stringResource(Res.string.firmware_last_failure, it) to true }
                        is FwStatus.Starting -> (
                            s.downloadUrl?.let { stringResource(Res.string.firmware_downloading, it.substringAfterLast('/')) }
                                ?: stringResource(Res.string.firmware_starting)
                            ) to false
                        is FwStatus.InProgress -> stringResource(Res.string.firmware_installing, (s.progress * 100).toInt()) to false
                        FwStatus.WaitingForReboot -> stringResource(Res.string.firmware_rebooting) to false
                        is FwStatus.Failed -> stringResource(Res.string.firmware_failed, s.error) to true
                    }
                    statusText?.let { (text, isError) ->
                        Text(
                            text, Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    when (val s = fw.status) {
                        is FwStatus.InProgress ->
                            LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth().padding(16.dp))
                        is FwStatus.Starting -> if (s.downloadUrl != null) {
                            Text(
                                s.downloadUrl!!, Modifier.padding(horizontal = 16.dp),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val fraction = s.downloadProgress
                            if (fraction != null) {
                                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().padding(16.dp))
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(16.dp))
                            }
                        }
                        else -> Unit
                    }
                    if (statusText == null) androidx.compose.foundation.layout.Spacer(Modifier.padding(4.dp))
                }
            }
            UpdateCard(fw.update, busy = busy, inRecovery = fw.inRecovery, onCheck = onCheckForUpdate, onInstall = onInstallUpdate)
            Hint(stringResource(Res.string.firmware_help), Modifier.padding(horizontal = 0.dp))
            Button(onClick = onPickFile, enabled = !busy) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                Text(stringResource(Res.string.action_choose_pbz), Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun UpdateCard(update: UpdateCheck, busy: Boolean, inRecovery: Boolean, onCheck: () -> Unit, onInstall: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column {
            val checking = update is UpdateCheck.Checking || update is UpdateCheck.Unknown
            SettingRow(
                headline = when (update) {
                    is UpdateCheck.Available -> stringResource(Res.string.firmware_update_available, update.version)
                    UpdateCheck.UpToDate -> stringResource(Res.string.firmware_up_to_date)
                    is UpdateCheck.Failed -> stringResource(Res.string.firmware_check_failed)
                    UpdateCheck.Checking, UpdateCheck.Unknown -> stringResource(Res.string.firmware_checking)
                },
                supporting = when (update) {
                    is UpdateCheck.Failed -> update.error
                    is UpdateCheck.Available -> update.url.ifBlank { stringResource(Res.string.firmware_update_source) }
                    else -> stringResource(Res.string.firmware_update_source)
                },
                icon = Icons.Outlined.SystemUpdate,
                trailing = { if (checking) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) },
            )
            if (update is UpdateCheck.Available && update.notes.isNotBlank()) {
                Text(
                    update.notes.trim(), Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 12,
                )
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onCheck, enabled = !checking && !busy) { Text(stringResource(Res.string.action_check_updates)) }
                if (update is UpdateCheck.Available) {
                    Button(onClick = onInstall, enabled = !busy && !inRecovery, modifier = Modifier.padding(start = 8.dp)) {
                        Text(stringResource(Res.string.action_install))
                    }
                }
            }
        }
    }
}

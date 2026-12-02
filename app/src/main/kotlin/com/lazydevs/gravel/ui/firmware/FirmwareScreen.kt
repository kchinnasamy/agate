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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.R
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
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); onMessageShown() } }
    state.pending?.let { file ->
        AlertDialog(
            onDismissRequest = onCancel,
            title = { Text(stringResource(R.string.firmware_confirm_title, file.name)) },
            text = { Text(stringResource(R.string.firmware_confirm_text, state.firmware.watchName.orEmpty())) },
            confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.action_install)) } },
            dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    val fw = state.firmware
    val busy = fw.status is FwStatus.Starting || fw.status is FwStatus.InProgress || fw.status is FwStatus.WaitingForReboot
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { GravelTopBar(stringResource(R.string.firmware_title), onBack) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (!fw.connected) {
                Hint(stringResource(R.string.firmware_no_watch))
                return@Column
            }
            Card(Modifier.fillMaxWidth()) {
                Column {
                    SettingRow(
                        headline = fw.watchName.orEmpty(),
                        supporting = if (fw.inRecovery) stringResource(R.string.firmware_in_recovery, fw.version.orEmpty())
                        else stringResource(R.string.firmware_current, fw.version.orEmpty()),
                        icon = Icons.Outlined.Watch,
                    )
                    val statusText: Pair<String, Boolean>? = when (val s = fw.status) {
                        is FwStatus.Idle -> s.lastFailure?.let { stringResource(R.string.firmware_last_failure, it) to true }
                        FwStatus.Starting -> stringResource(R.string.firmware_starting) to false
                        is FwStatus.InProgress -> stringResource(R.string.firmware_installing, (s.progress * 100).toInt()) to false
                        FwStatus.WaitingForReboot -> stringResource(R.string.firmware_rebooting) to false
                        is FwStatus.Failed -> stringResource(R.string.firmware_failed, s.error) to true
                    }
                    statusText?.let { (text, isError) ->
                        Text(
                            text, Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    (fw.status as? FwStatus.InProgress)?.let { s ->
                        LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth().padding(16.dp))
                    }
                    if (statusText == null) androidx.compose.foundation.layout.Spacer(Modifier.padding(4.dp))
                }
            }
            Hint(stringResource(R.string.firmware_help), Modifier.padding(horizontal = 0.dp))
            Button(onClick = onPickFile, enabled = !busy) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                Text(stringResource(R.string.action_choose_pbz), Modifier.padding(start = 8.dp))
            }
        }
    }
}

package com.lazydevs.gravel.ui.firmware

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.R
import com.lazydevs.gravel.firmware.FwStatus

@OptIn(ExperimentalMaterial3Api::class)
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
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.firmware_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!fw.connected) {
                Text(stringResource(R.string.firmware_no_watch), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(fw.watchName.orEmpty(), style = MaterialTheme.typography.titleMedium)
                Text(
                    if (fw.inRecovery) stringResource(R.string.firmware_in_recovery, fw.version.orEmpty())
                    else stringResource(R.string.firmware_current, fw.version.orEmpty()),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                when (val s = fw.status) {
                    is FwStatus.Idle -> s.lastFailure?.let { Text(stringResource(R.string.firmware_last_failure, it), color = MaterialTheme.colorScheme.error) }
                    FwStatus.Starting -> Text(stringResource(R.string.firmware_starting))
                    is FwStatus.InProgress -> {
                        Text(stringResource(R.string.firmware_installing, (s.progress * 100).toInt()))
                        LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
                    }
                    FwStatus.WaitingForReboot -> Text(stringResource(R.string.firmware_rebooting))
                    is FwStatus.Failed -> Text(stringResource(R.string.firmware_failed, s.error), color = MaterialTheme.colorScheme.error)
                }
                Text(stringResource(R.string.firmware_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = onPickFile, enabled = !busy) { Text(stringResource(R.string.action_choose_pbz)) }
            }
        }
    }
}

package com.lazydevs.gravel.ui.developer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.R
import com.lazydevs.gravel.ui.theme.GravelTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperScreen(
    state: DeveloperState,
    onBack: () -> Unit,
    onDevConnectionChange: (Boolean) -> Unit,
    onExportLogs: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.developer_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.developer_connection), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        when {
                            !state.watchConnected -> stringResource(R.string.developer_needs_watch)
                            state.devConnectionActive && state.endpoint != null -> stringResource(R.string.developer_listening, state.endpoint)
                            state.devConnectionActive -> stringResource(R.string.developer_no_wifi)
                            else -> stringResource(R.string.developer_connection_description)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.devConnectionError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                }
                Spacer(Modifier.width(12.dp))
                Switch(checked = state.devConnectionActive, enabled = state.watchConnected, onCheckedChange = onDevConnectionChange)
            }
            HorizontalDivider()
            Text(stringResource(R.string.developer_logs), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.developer_logs_description), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onExportLogs, enabled = !state.exporting) {
                Text(stringResource(if (state.exporting) R.string.developer_exporting else R.string.action_export_logs))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DeveloperScreenPreview() = GravelTheme {
    DeveloperScreen(
        state = DeveloperState(watchConnected = true, devConnectionActive = true, endpoint = "192.168.1.20:9000"),
        onBack = {}, onDevConnectionChange = {}, onExportLogs = {},
    )
}

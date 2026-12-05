package com.lazydevs.gravel.ui.developer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.res.*
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.SettingRow
import com.lazydevs.gravel.ui.components.SwitchRow
import com.lazydevs.gravel.ui.theme.GravelTheme

@Composable
fun DeveloperScreen(
    state: DeveloperState,
    onBack: () -> Unit,
    onDevConnectionChange: (Boolean) -> Unit,
    onExportLogs: () -> Unit,
) {
    Scaffold(topBar = { GravelTopBar(stringResource(Res.string.developer_title), onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.devConnectionSupported) Card(Modifier.fillMaxWidth()) {
                Column {
                    SwitchRow(
                        headline = stringResource(Res.string.developer_connection),
                        supporting = when {
                            !state.watchConnected -> stringResource(Res.string.developer_needs_watch)
                            state.devConnectionActive && state.endpoint != null -> stringResource(Res.string.developer_listening, state.endpoint!!)
                            state.devConnectionActive -> stringResource(Res.string.developer_no_wifi)
                            else -> stringResource(Res.string.developer_connection_description)
                        },
                        icon = Icons.Outlined.Lan,
                        checked = state.devConnectionActive,
                        enabled = state.watchConnected,
                        onCheckedChange = onDevConnectionChange,
                    )
                    state.devConnectionError?.let {
                        Text(it, Modifier.padding(start = 56.dp, end = 16.dp, bottom = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                SettingRow(
                    headline = stringResource(Res.string.developer_logs),
                    supporting = stringResource(Res.string.developer_logs_description),
                    icon = Icons.Outlined.Description,
                    trailing = {
                        FilledTonalButton(onClick = onExportLogs, enabled = !state.exporting) {
                            Text(stringResource(if (state.exporting) Res.string.developer_exporting else Res.string.action_export))
                        }
                    },
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DeveloperScreenPreview() = GravelTheme {
    DeveloperScreen(
        state = DeveloperState(watchConnected = true, devConnectionActive = true, endpoint = "10.0.0.2:9000"),
        onBack = {}, onDevConnectionChange = {}, onExportLogs = {},
    )
}

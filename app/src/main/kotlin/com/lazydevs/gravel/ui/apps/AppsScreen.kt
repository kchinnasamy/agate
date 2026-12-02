package com.lazydevs.gravel.ui.apps

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.lazydevs.gravel.apps.LockerAppKind
import com.lazydevs.gravel.apps.LockerAppRow
import com.lazydevs.gravel.ui.theme.GravelTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
    state: AppsState,
    onBack: () -> Unit,
    onLaunch: (id: String) -> Unit,
    onRemove: (id: String, title: String) -> Unit,
    onConfigure: (id: String, title: String) -> Unit,
    onMessageShown: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); onMessageShown() }
    }
    var removeTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val removeRow = state.apps.firstOrNull { it.id == removeTarget }
    if (removeRow != null) {
        AlertDialog(
            onDismissRequest = { removeTarget = null },
            title = { Text(stringResource(R.string.apps_remove_title, removeRow.title)) },
            text = { Text(stringResource(R.string.apps_remove_text)) },
            confirmButton = {
                TextButton(onClick = { onRemove(removeRow.id, removeRow.title); removeTarget = null }) { Text(stringResource(R.string.action_remove)) }
            },
            dismissButton = { TextButton(onClick = { removeTarget = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    val facesTitle = stringResource(R.string.apps_watchfaces)
    val appsTitle = stringResource(R.string.apps_watchapps)
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.apps_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            state.installing?.let { name ->
                item {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(stringResource(R.string.apps_installing, name), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.width(8.dp))
                        LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
                    }
                }
            }
            item { Text(stringResource(R.string.apps_how_to_install), Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            section(facesTitle, state.watchfaces, onLaunch, onConfigure) { removeTarget = it }
            section(appsTitle, state.watchapps, onLaunch, onConfigure) { removeTarget = it }
            if (!state.loading && state.apps.isEmpty()) {
                item { Text(stringResource(R.string.apps_empty), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.section(
    title: String,
    rows: List<LockerAppRow>,
    onLaunch: (String) -> Unit,
    onConfigure: (String, String) -> Unit,
    onAskRemove: (String) -> Unit,
) {
    if (rows.isEmpty()) return
    item(key = "section:$title") {
        Text(title, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium)
    }
    items(rows.size, key = { rows[it].id }) { i ->
        val app = rows[i]
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(app.title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    listOfNotNull(app.developer.takeIf { it.isNotBlank() }, app.version, if (app.sideloaded) "sideloaded" else null).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!app.system) {
                TextButton(onClick = { onAskRemove(app.id) }) { Text(stringResource(R.string.action_remove)) }
            }
            if (app.configurable) {
                TextButton(onClick = { onConfigure(app.id, app.title) }) { Text(stringResource(R.string.action_settings)) }
            }
            OutlinedButton(onClick = { onLaunch(app.id) }) { Text(stringResource(R.string.action_open)) }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AppsScreenPreview() = GravelTheme {
    AppsScreen(
        state = AppsState(
            loading = false,
            apps = listOf(
                LockerAppRow("1", "Simplicity", "Pebble", "1.0", LockerAppKind.Watchface, sideloaded = false, system = true),
                LockerAppRow("2", "Wristotle", "Lazy Devs", "0.9.1", LockerAppKind.Watchapp, sideloaded = true, system = false, configurable = true),
            ),
        ),
        onBack = {}, onLaunch = {}, onRemove = { _, _ -> }, onConfigure = { _, _ -> }, onMessageShown = {},
    )
}

package com.lazydevs.gravel.ui.apps

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.LetterTile
import com.lazydevs.gravel.ui.components.NavRow
import com.lazydevs.gravel.ui.components.SectionHeader
import com.lazydevs.gravel.ui.components.SettingRow
import com.lazydevs.gravel.ui.theme.GravelTheme

@Composable
fun AppsScreen(
    state: AppsState,
    onBack: () -> Unit,
    onLaunch: (id: String) -> Unit,
    onRemove: (id: String, title: String) -> Unit,
    onConfigure: (id: String, title: String) -> Unit,
    onMessageShown: () -> Unit,
) {
    Scaffold(topBar = { GravelTopBar(stringResource(R.string.apps_title), onBack) }) { padding ->
        AppsContent(state, onLaunch, onRemove, onConfigure, onMessageShown, Modifier.padding(padding))
    }
}

/** The locker list with its remove dialog and snackbar; used standalone and inside the Apps tab. */
@Composable
fun AppsContent(
    state: AppsState,
    onLaunch: (id: String) -> Unit,
    onRemove: (id: String, title: String) -> Unit,
    onConfigure: (id: String, title: String) -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
    /** When given, the list opens with a row that leads to the store. */
    onOpenStore: (() -> Unit)? = null,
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
    Box(modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
            state.installing?.let { name ->
                item {
                    Card(Modifier.fillMaxWidth().padding(16.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(stringResource(R.string.apps_installing, name), style = MaterialTheme.typography.bodyMedium)
                            LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
                        }
                    }
                }
            }
            item {
                if (onOpenStore != null) {
                    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        NavRow(
                            headline = stringResource(R.string.store_browse_title),
                            supporting = stringResource(R.string.store_browse_hint),
                            icon = Icons.Outlined.Storefront,
                            onClick = onOpenStore,
                        )
                    }
                } else {
                    SettingRow(
                        headline = stringResource(R.string.apps_install_title),
                        supporting = stringResource(R.string.apps_how_to_install),
                        icon = Icons.Outlined.Info,
                    )
                }
            }
            section(facesTitle, state.watchfaces, onLaunch, onConfigure) { removeTarget = it }
            section(appsTitle, state.watchapps, onLaunch, onConfigure) { removeTarget = it }
            if (!state.loading && state.apps.isEmpty()) {
                item { Hint(stringResource(R.string.apps_empty)) }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

private fun LazyListScope.section(
    title: String,
    rows: List<LockerAppRow>,
    onLaunch: (String) -> Unit,
    onConfigure: (String, String) -> Unit,
    onAskRemove: (String) -> Unit,
) {
    if (rows.isEmpty()) return
    item(key = "section:$title") { SectionHeader(title) }
    items(rows.size, key = { rows[it].id }) { i ->
        val app = rows[i]
        var menu by remember { mutableStateOf(false) }
        SettingRow(
            headline = app.title,
            supporting = listOfNotNull(
                app.developer.takeIf { it.isNotBlank() },
                app.version,
                if (app.sideloaded) stringResource(R.string.apps_sideloaded) else null,
            ).joinToString(" · ").ifEmpty { null },
            leading = { LetterTile(app.title) },
            onClick = { onLaunch(app.id) },
            trailing = {
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.action_more))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_open_on_watch)) },
                            leadingIcon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null) },
                            onClick = { menu = false; onLaunch(app.id) },
                        )
                        if (app.configurable) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_settings)) },
                                leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                                onClick = { menu = false; onConfigure(app.id, app.title) },
                            )
                        }
                        if (!app.system) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_remove)) },
                                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                                onClick = { menu = false; onAskRemove(app.id) },
                            )
                        }
                    }
                }
            },
        )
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

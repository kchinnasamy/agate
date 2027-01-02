package com.lazydevs.agate.ui.apps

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
import com.lazydevs.agate.apps.AppPermission
import com.lazydevs.agate.apps.PermissionAsk
import com.lazydevs.agate.apps.PermissionState
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.Flow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.lazydevs.agate.ui.components.InsetDivider
import com.lazydevs.agate.ui.components.SwitchRow
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.size
import org.jetbrains.compose.resources.pluralStringResource
import com.lazydevs.agate.res.*
import com.lazydevs.agate.apps.LockerAppKind
import com.lazydevs.agate.apps.LockerAppRow
import com.lazydevs.agate.ui.components.AgateTopBar
import com.lazydevs.agate.ui.components.Hint
import com.lazydevs.agate.ui.components.LetterTile
import com.lazydevs.agate.ui.components.NavRow
import com.lazydevs.agate.ui.components.SectionHeader
import com.lazydevs.agate.ui.components.SettingRow
import com.lazydevs.agate.ui.theme.AgateTheme

@Composable
fun AppsScreen(
    state: AppsState,
    onBack: () -> Unit,
    onLaunch: (id: String) -> Unit,
    onRemove: (id: String, title: String) -> Unit,
    onConfigure: (id: String, title: String) -> Unit,
    onMessageShown: () -> Unit,
    onConfirmReview: (Map<String, Boolean>) -> Unit,
    onCancelReview: () -> Unit,
    onAnswerPermissions: (appId: String, allow: Boolean) -> Unit,
    permissionsOf: ((id: String) -> Flow<List<AppPermission>?>)? = null,
    onSetPermission: (id: String, key: String, allow: Boolean) -> Unit = { _, _, _ -> },
) {
    Scaffold(topBar = { AgateTopBar(stringResource(Res.string.apps_title), onBack) }) { padding ->
        AppsContent(
            state, onLaunch, onRemove, onConfigure, onMessageShown,
            onConfirmReview = onConfirmReview, onCancelReview = onCancelReview,
            onAnswerPermissions = onAnswerPermissions, modifier = Modifier.padding(padding),
            permissionsOf = permissionsOf, onSetPermission = onSetPermission,
        )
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
    onConfirmReview: (Map<String, Boolean>) -> Unit,
    onCancelReview: () -> Unit,
    /** Allow (true) or deny every permission an app is waiting on. */
    onAnswerPermissions: (appId: String, allow: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    /** When given, the list opens with a row that leads to the store. */
    onOpenStore: (() -> Unit)? = null,
    onOpenOptions: (() -> Unit)? = null,
    onMove: (id: String, delta: Int) -> Unit = { _, _ -> },
    onCheckUpdates: (() -> Unit)? = null,
    onUpdate: (id: String) -> Unit = {},
    onOpenActivity: (() -> Unit)? = null,
    onOpenPermissionUse: (() -> Unit)? = null,
    onOpenDataUsage: (() -> Unit)? = null,
    onOpenBuiltInPlugins: (() -> Unit)? = null,
    /** An app's permissions and answers; when given, each app's menu can open them. */
    permissionsOf: ((id: String) -> Flow<List<AppPermission>?>)? = null,
    onSetPermission: (id: String, key: String, allow: Boolean) -> Unit = { _, _, _ -> },
) {
    val snackbar = remember { SnackbarHostState() }
    state.review?.let { pending -> PermissionReviewDialog(pending.file.name, pending.asks, onConfirm = onConfirmReview, onDismiss = onCancelReview) }
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); onMessageShown() }
    }
    var removeTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val removeRow = state.apps.firstOrNull { it.id == removeTarget }
    if (removeRow != null) {
        AlertDialog(
            onDismissRequest = { removeTarget = null },
            title = { Text(stringResource(Res.string.apps_remove_title, removeRow.title)) },
            text = { Text(stringResource(Res.string.apps_remove_text)) },
            confirmButton = {
                TextButton(onClick = { onRemove(removeRow.id, removeRow.title); removeTarget = null }) { Text(stringResource(Res.string.action_remove)) }
            },
            dismissButton = { TextButton(onClick = { removeTarget = null }) { Text(stringResource(Res.string.action_cancel)) } },
        )
    }
    var permissionsTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val permissionsRow = state.apps.firstOrNull { it.id == permissionsTarget }
    if (permissionsRow != null && permissionsOf != null) {
        val permissions by remember(permissionsRow.id) { permissionsOf(permissionsRow.id) }.collectAsState(null)
        AppPermissionsDialog(
            permissionsRow.title, permissions,
            onSet = { key, allow -> onSetPermission(permissionsRow.id, key, allow) },
            onDismiss = { permissionsTarget = null },
        )
    }
    val onAskPermissions: ((String) -> Unit)? = permissionsOf?.let { { id: String -> permissionsTarget = id } }
    val facesTitle = stringResource(Res.string.apps_watchfaces)
    val appsTitle = stringResource(Res.string.apps_watchapps)
    val pluginsTitle = stringResource(Res.string.apps_plugins)
    Box(modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
            state.installing?.let { name ->
                item {
                    Card(Modifier.fillMaxWidth().padding(16.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(stringResource(Res.string.apps_installing, name), style = MaterialTheme.typography.bodyMedium)
                            LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp))
                        }
                    }
                }
            }
            items(state.permissionRequests.size, key = { "request:" + state.permissionRequests[it].appId }) { i ->
                val request = state.permissionRequests[i]
                Card(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(Res.string.apps_permission_request_title, request.title), style = MaterialTheme.typography.titleSmall)
                        request.asks.forEach { ask ->
                            Text(
                                listOfNotNull(permissionLabel(ask.key), ask.reason).joinToString(": "),
                                Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { onAnswerPermissions(request.appId, false) }) { Text(stringResource(Res.string.action_deny)) }
                            TextButton(onClick = { onAnswerPermissions(request.appId, true) }) { Text(stringResource(Res.string.action_allow)) }
                        }
                    }
                }
            }
            item {
                if (onOpenStore != null) {
                    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Column {
                            NavRow(
                                headline = stringResource(Res.string.store_browse_title),
                                supporting = stringResource(Res.string.store_browse_hint),
                                icon = Icons.Outlined.Storefront,
                                onClick = onOpenStore,
                            )
                            if (onCheckUpdates != null) {
                                InsetDivider()
                                val upd = state.updates
                                SettingRow(
                                    headline = stringResource(Res.string.apps_check_updates),
                                    supporting = when {
                                        upd.checking -> stringResource(Res.string.apps_checking_updates)
                                        !upd.checked -> stringResource(Res.string.apps_check_updates_hint)
                                        upd.available.isEmpty() -> stringResource(Res.string.apps_up_to_date)
                                        else -> pluralStringResource(Res.plurals.apps_updates_available, upd.available.size, upd.available.size)
                                    },
                                    icon = Icons.Outlined.Update,
                                    enabled = !upd.checking,
                                    onClick = onCheckUpdates,
                                    trailing = { if (upd.checking) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) },
                                )
                            }
                            if (onOpenPermissionUse != null) {
                                InsetDivider()
                                NavRow(
                                    headline = stringResource(Res.string.permission_use_title),
                                    supporting = stringResource(Res.string.permission_use_row_hint),
                                    icon = Icons.Outlined.Shield,
                                    onClick = onOpenPermissionUse,
                                )
                            }
                            if (onOpenDataUsage != null) {
                                InsetDivider()
                                NavRow(
                                    headline = stringResource(Res.string.data_usage_title),
                                    supporting = stringResource(Res.string.data_usage_row_hint),
                                    icon = Icons.Outlined.DataUsage,
                                    onClick = onOpenDataUsage,
                                )
                            }
                            if (onOpenBuiltInPlugins != null) {
                                InsetDivider()
                                NavRow(
                                    headline = stringResource(Res.string.builtin_plugins_title),
                                    supporting = stringResource(Res.string.builtin_plugins_row_hint),
                                    icon = Icons.Outlined.Extension,
                                    onClick = onOpenBuiltInPlugins,
                                )
                            }
                            if (onOpenActivity != null) {
                                InsetDivider()
                                NavRow(
                                    headline = stringResource(Res.string.activity_title),
                                    supporting = stringResource(Res.string.activity_row_hint),
                                    icon = Icons.Outlined.History,
                                    onClick = onOpenActivity,
                                )
                            }
                            if (onOpenOptions != null) {
                                InsetDivider()
                                NavRow(
                                    headline = stringResource(Res.string.app_options_title),
                                    supporting = stringResource(Res.string.app_options_summary),
                                    icon = Icons.Outlined.Tune,
                                    onClick = onOpenOptions,
                                )
                            }
                        }
                    }
                } else {
                    SettingRow(
                        headline = stringResource(Res.string.apps_install_title),
                        supporting = stringResource(Res.string.apps_how_to_install),
                        icon = Icons.Outlined.Info,
                    )
                }
            }
            section(facesTitle, state.watchfaces, state.updates.available, onLaunch, onConfigure, onMove, onUpdate, onAskPermissions = onAskPermissions) { removeTarget = it }
            section(appsTitle, state.watchapps, state.updates.available, onLaunch, onConfigure, onMove, onUpdate, onAskPermissions = onAskPermissions) { removeTarget = it }
            if (state.plugins.isNotEmpty()) {
                section(pluginsTitle, state.plugins, state.updates.available, onLaunch, onConfigure, onMove, onUpdate, onWatch = false, onAskPermissions = onAskPermissions) { removeTarget = it }
                item { Hint(stringResource(Res.string.apps_plugins_hint)) }
            }
            if (!state.loading && state.apps.isEmpty()) {
                item { Hint(stringResource(Res.string.apps_empty)) }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

private fun LazyListScope.section(
    title: String,
    rows: List<LockerAppRow>,
    updates: Map<String, com.lazydevs.agate.store.StoreApp>,
    onLaunch: (String) -> Unit,
    onConfigure: (String, String) -> Unit,
    onMove: (String, Int) -> Unit,
    onUpdate: (String) -> Unit,
    /** False for plugins: they run on the phone, so there is nothing to open or order on the watch. */
    onWatch: Boolean = true,
    onAskPermissions: ((String) -> Unit)? = null,
    onAskRemove: (String) -> Unit,
) {
    if (rows.isEmpty()) return
    item(key = "section:$title") { SectionHeader(title) }
    items(rows.size, key = { rows[it].id }) { i ->
        val app = rows[i]
        var menu by remember { mutableStateOf(false) }
        val update = updates[app.id]
        SettingRow(
            headline = app.title,
            supporting = listOfNotNull(
                app.developer.takeIf { it.isNotBlank() },
                app.version,
                if (app.sideloaded) stringResource(Res.string.apps_sideloaded) else null,
                update?.version?.let { stringResource(Res.string.apps_update_to, it) },
            ).joinToString(" · ").ifEmpty { null },
            leading = { LetterTile(app.title) },
            onClick = {
                if (onWatch) onLaunch(app.id) else if (app.configurable) onConfigure(app.id, app.title) else menu = true
            },
            trailing = {
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(Res.string.action_more))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        if (onWatch) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.action_open_on_watch)) },
                                leadingIcon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null) },
                                onClick = { menu = false; onLaunch(app.id) },
                            )
                        }
                        if (app.configurable) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.action_settings)) },
                                leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                                onClick = { menu = false; onConfigure(app.id, app.title) },
                            )
                        }
                        if (update != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.action_update)) },
                                leadingIcon = { Icon(Icons.Outlined.Update, contentDescription = null) },
                                onClick = { menu = false; onUpdate(app.id) },
                            )
                        }
                        if (onWatch && i > 0) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.action_move_up)) },
                                leadingIcon = { Icon(Icons.Outlined.ArrowUpward, contentDescription = null) },
                                onClick = { menu = false; onMove(app.id, -1) },
                            )
                        }
                        if (onWatch && i < rows.lastIndex) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.action_move_down)) },
                                leadingIcon = { Icon(Icons.Outlined.ArrowDownward, contentDescription = null) },
                                onClick = { menu = false; onMove(app.id, 1) },
                            )
                        }
                        if (onAskPermissions != null && !app.system) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.action_permissions)) },
                                leadingIcon = { Icon(Icons.Outlined.Shield, contentDescription = null) },
                                onClick = { menu = false; onAskPermissions(app.id) },
                            )
                        }
                        if (!app.system) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.action_remove)) },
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
private fun AppsScreenPreview() = AgateTheme {
    AppsScreen(
        state = AppsState(
            loading = false,
            apps = listOf(
                LockerAppRow("1", "Simplicity", "Pebble", "1.0", LockerAppKind.Watchface, sideloaded = false, system = true),
                LockerAppRow("2", "Wristotle", "Lazy Devs", "0.9.1", LockerAppKind.Watchapp, sideloaded = true, system = false, configurable = true),
            ),
        ),
        onBack = {}, onLaunch = {}, onRemove = { _, _ -> }, onConfigure = { _, _ -> }, onMessageShown = {},
        onConfirmReview = {}, onCancelReview = {}, onAnswerPermissions = { _, _ -> },
    )
}

/** Asks about the permissions a sideloaded app declares; pre-granted ones start on. */
@Composable
internal fun PermissionReviewDialog(name: String, asks: List<PermissionAsk>, onConfirm: (Map<String, Boolean>) -> Unit, onDismiss: () -> Unit) {
    val answers = remember(asks) { mutableStateMapOf<String, Boolean>().apply { asks.forEach { put(it.key, it.preGranted || it.required) } } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.apps_permissions_title, name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(Res.string.apps_permissions_text), style = MaterialTheme.typography.bodyMedium)
                asks.forEach { ask ->
                    SwitchRow(
                        headline = permissionLabel(ask.key),
                        supporting = listOfNotNull(ask.reason, if (ask.required) stringResource(Res.string.apps_permission_required) else null).joinToString(" · ").ifEmpty { null },
                        checked = answers[ask.key] == true,
                        onCheckedChange = { answers[ask.key] = it },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(answers.toMap()) }) { Text(stringResource(Res.string.action_install)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

/** What an installed app may do, one switch per permission; a switch saves its answer at once. */
@Composable
internal fun AppPermissionsDialog(title: String, permissions: List<AppPermission>?, onSet: (key: String, allow: Boolean) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.apps_app_permissions_title, title)) },
        text = {
            when {
                permissions == null -> CircularProgressIndicator()
                permissions.isEmpty() -> Text(stringResource(Res.string.apps_app_permissions_none), style = MaterialTheme.typography.bodyMedium)
                else -> Column(Modifier.verticalScroll(rememberScrollState())) {
                    permissions.forEach { permission ->
                        SwitchRow(
                            headline = permissionLabel(permission.key),
                            supporting = listOfNotNull(
                                // The package or domain a scoped key covers, e.g. PebbleKit2/<package>.
                                permission.key.substringAfter('/', "").ifEmpty { null },
                                permission.reason,
                                if (permission.required) stringResource(Res.string.apps_permission_required) else null,
                                when (permission.state) {
                                    PermissionState.AllowedByDefault -> stringResource(Res.string.apps_permission_default)
                                    PermissionState.Waiting -> stringResource(Res.string.apps_permission_waiting)
                                    else -> null
                                },
                            ).joinToString(" · ").ifEmpty { null },
                            checked = permission.state == PermissionState.Allowed || permission.state == PermissionState.AllowedByDefault,
                            onCheckedChange = { onSet(permission.key, it) },
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_done)) } },
    )
}

/** A readable name for a permission key; a scoped key (`Internet/<domain>`) is named by its permission. */
@Composable
internal fun permissionLabel(key: String): String = when (key.substringBefore('/')) {
    "Internet", "GlobalInternet" -> stringResource(Res.string.perm_internet)
    "LocalNetwork" -> stringResource(Res.string.perm_local_network)
    "Location" -> stringResource(Res.string.perm_location)
    "WatchMicrophone" -> stringResource(Res.string.perm_microphone)
    "Health" -> stringResource(Res.string.perm_health)
    "Notifications", "ShowNotifications" -> stringResource(Res.string.perm_notifications)
    "Calendar" -> stringResource(Res.string.perm_calendar)
    "Contacts" -> stringResource(Res.string.perm_contacts)
    "Timeline" -> stringResource(Res.string.perm_timeline)
    "ReadWatchSettings", "WriteWatchSettings" -> stringResource(Res.string.perm_watch_settings)
    "ReadMusic", "ControlMusic" -> stringResource(Res.string.perm_music)
    "ReadApps", "LaunchApps" -> stringResource(Res.string.perm_apps)
    "FindMyPhone" -> stringResource(Res.string.perm_find_phone)
    "ReadFiles", "WriteFiles" -> stringResource(Res.string.perm_files)
    "LegacyPebbleKit", "PebbleKit2" -> stringResource(Res.string.perm_companion)
    else -> key.substringBefore('/')
}

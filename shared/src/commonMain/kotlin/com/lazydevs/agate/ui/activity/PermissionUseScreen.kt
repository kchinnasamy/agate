package com.lazydevs.agate.ui.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lazydevs.agate.activity.PermissionHolder
import com.lazydevs.agate.activity.PermissionUse
import com.lazydevs.agate.apps.AppPermission
import com.lazydevs.agate.res.*
import com.lazydevs.agate.ui.apps.AppPermissionsDialog
import com.lazydevs.agate.ui.apps.permissionLabel
import com.lazydevs.agate.ui.components.AgateTopBar
import com.lazydevs.agate.ui.components.Hint
import com.lazydevs.agate.ui.components.InsetDivider
import com.lazydevs.agate.ui.components.ScreenPadding
import com.lazydevs.agate.ui.components.SettingRow
import com.lazydevs.agate.util.formatDateTime
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Every permission some app is allowed, with the apps that hold it. Tapping an app opens its
 * permission switches, the same ones as Watch apps → ⋮ → Permissions.
 */
@Composable
fun PermissionUseScreen(
    uses: List<PermissionUse>?,
    permissionsOf: (appId: String) -> Flow<List<AppPermission>?>,
    onSetPermission: (appId: String, key: String, allow: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val openHolder = uses?.flatMap { it.holders }?.firstOrNull { it.appId == open }
    if (open != null) {
        val permissions by remember(open) { permissionsOf(open!!) }.collectAsState(null)
        AppPermissionsDialog(
            openHolder?.appName ?: stringResource(Res.string.activity_removed_app),
            permissions,
            onSet = { key, allow -> onSetPermission(open!!, key, allow) },
            onDismiss = { open = null },
        )
    }
    Scaffold(topBar = { AgateTopBar(stringResource(Res.string.permission_use_title), onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (uses == null) return@LazyColumn
            item { Hint(stringResource(if (uses.isEmpty()) Res.string.permission_use_empty else Res.string.permission_use_intro), Modifier.padding(horizontal = 0.dp)) }
            items(uses.size, key = { uses[it].permission }) { index ->
                PermissionGroup(uses[index], onOpenApp = { open = it })
            }
        }
    }
}

@Composable
private fun PermissionGroup(use: PermissionUse, onOpenApp: (String) -> Unit) {
    var expanded by rememberSaveable(use.permission) { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column {
            SettingRow(
                headline = groupLabel(use.permission),
                supporting = pluralStringResource(Res.plurals.permission_use_app_count, use.holders.size, use.holders.size),
                trailing = { Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null) },
                onClick = { expanded = !expanded },
            )
            if (expanded) {
                use.holders.forEach { holder ->
                    InsetDivider()
                    SettingRow(
                        headline = holder.appName ?: stringResource(Res.string.activity_removed_app),
                        supporting = holderLine(use.permission, holder),
                        onClick = { onOpenApp(holder.appId) },
                    )
                }
            }
        }
    }
}

/** What it covers, when it was last used, and whether the user or the default allowed it. */
@Composable
private fun holderLine(permission: String, holder: PermissionHolder): String {
    val everything = when {
        !holder.unscoped -> null
        permission == "Internet" -> stringResource(Res.string.permission_use_any_website)
        permission == "Notifications" -> stringResource(Res.string.permission_use_all_apps)
        else -> null
    }
    val used = holder.lastUsed?.let { stringResource(Res.string.permission_use_used, formatDateTime(it.toEpochMilliseconds())) }
        ?: stringResource(Res.string.permission_use_not_used)
    return listOfNotNull(
        (listOfNotNull(everything) + holder.scopes).joinToString().ifEmpty { null },
        used,
        if (holder.automatic) stringResource(Res.string.apps_permission_default) else null,
    ).joinToString(" · ")
}

/** A scoped permission is named by what its scopes add up to. */
@Composable
private fun groupLabel(permission: String): String = when (permission) {
    "Internet" -> stringResource(Res.string.permission_use_group_internet)
    "Notifications" -> stringResource(Res.string.permission_use_group_notifications)
    "PebbleKit2" -> stringResource(Res.string.permission_use_group_pebblekit)
    else -> permissionLabel(permission)
}

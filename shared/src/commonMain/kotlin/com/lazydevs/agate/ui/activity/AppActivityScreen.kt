package com.lazydevs.agate.ui.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lazydevs.agate.activity.ActivityAction
import com.lazydevs.agate.activity.ActivityEntry
import com.lazydevs.agate.res.*
import com.lazydevs.agate.ui.components.AgateTopBar
import com.lazydevs.agate.ui.components.Hint
import com.lazydevs.agate.ui.components.InsetDivider
import com.lazydevs.agate.ui.components.ScreenPadding
import com.lazydevs.agate.ui.components.SettingRow
import com.lazydevs.agate.util.formatDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private enum class Grouping { ByApp, ByPlugin }

/** What apps had plugins do on the phone, grouped by the app that asked or the plugin that acted. */
@Composable
fun AppActivityScreen(entries: List<ActivityEntry>?, keptDays: Int, onBack: () -> Unit) {
    var grouping by rememberSaveable { mutableStateOf(Grouping.ByApp) }
    Scaffold(topBar = { AgateTopBar(stringResource(Res.string.activity_title), onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (entries == null) return@LazyColumn
            item {
                Hint(
                    stringResource(if (entries.isEmpty()) Res.string.activity_empty else Res.string.activity_intro, keptDays),
                    Modifier.padding(horizontal = 0.dp),
                )
            }
            if (entries.isEmpty()) return@LazyColumn
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(grouping == Grouping.ByApp, onClick = { grouping = Grouping.ByApp }, label = { Text(stringResource(Res.string.activity_by_app)) })
                    FilterChip(grouping == Grouping.ByPlugin, onClick = { grouping = Grouping.ByPlugin }, label = { Text(stringResource(Res.string.activity_by_plugin)) })
                }
            }
            val byApp = grouping == Grouping.ByApp
            val groups = entries.groupBy { if (byApp) it.appId else it.pluginId }.toList()
            items(groups.size, key = { "${grouping.name}/${groups[it].first}" }) { index ->
                val group = groups[index].second
                ActivityGroup(
                    title = if (byApp) appName(group.first()) else pluginName(group.first()),
                    entries = group,
                    showApp = !byApp,
                )
            }
        }
    }
}

@Composable
private fun ActivityGroup(title: String, entries: List<ActivityEntry>, showApp: Boolean) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val failed = entries.count { it.error != null }
    Card(Modifier.fillMaxWidth()) {
        Column {
            SettingRow(
                headline = title,
                supporting = listOfNotNull(
                    pluralStringResource(Res.plurals.activity_count, entries.size, entries.size),
                    if (failed > 0) pluralStringResource(Res.plurals.activity_failed_count, failed, failed) else null,
                ).joinToString(" · "),
                trailing = {
                    Icon(
                        if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = stringResource(if (expanded) Res.string.activity_hide else Res.string.activity_show),
                    )
                },
                onClick = { expanded = !expanded },
            )
            if (expanded) {
                entries.forEach { entry ->
                    InsetDivider()
                    SettingRow(
                        headline = describe(entry, showApp),
                        supporting = entry.error?.let { stringResource(Res.string.activity_failed, formatDateTime(entry.time.toEpochMilliseconds()), it) }
                            ?: formatDateTime(entry.time.toEpochMilliseconds()),
                    )
                }
            }
        }
    }
}

@Composable
private fun describe(entry: ActivityEntry, showApp: Boolean): String {
    val action = when (val a = entry.action) {
        is ActivityAction.WatchSettingOn -> stringResource(if (a.on) Res.string.activity_setting_on else Res.string.activity_setting_off, a.setting)
        is ActivityAction.WatchSettingValue -> stringResource(Res.string.activity_setting_value, a.setting, a.value)
        is ActivityAction.Other -> a.description
    }
    return if (showApp) "${appName(entry)}: $action" else "${pluginName(entry)}: $action"
}

@Composable
private fun appName(entry: ActivityEntry) = entry.appName ?: stringResource(Res.string.activity_removed_app)

@Composable
private fun pluginName(entry: ActivityEntry) = entry.pluginName ?: stringResource(Res.string.activity_removed_plugin)


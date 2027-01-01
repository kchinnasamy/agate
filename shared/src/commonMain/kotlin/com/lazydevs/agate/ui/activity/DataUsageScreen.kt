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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lazydevs.agate.activity.AppDataUsage
import com.lazydevs.agate.activity.Destination
import com.lazydevs.agate.activity.Traffic
import com.lazydevs.agate.res.*
import com.lazydevs.agate.ui.components.AgateTopBar
import com.lazydevs.agate.ui.components.Hint
import com.lazydevs.agate.ui.components.InsetDivider
import com.lazydevs.agate.ui.components.ScreenPadding
import com.lazydevs.agate.ui.components.SettingRow
import com.lazydevs.agate.util.decimal
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** How much each app sent and received on the phone's network, and where it went. */
@Composable
fun DataUsageScreen(usage: List<AppDataUsage>?, days: Int, onBack: () -> Unit) {
    Scaffold(topBar = { AgateTopBar(stringResource(Res.string.data_usage_title), onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (usage == null) return@LazyColumn
            item {
                Hint(stringResource(if (usage.isEmpty()) Res.string.data_usage_empty else Res.string.data_usage_intro, days), Modifier.padding(horizontal = 0.dp))
            }
            items(usage.size, key = { usage[it].appId }) { index -> AppUsage(usage[index]) }
        }
    }
}

@Composable
private fun AppUsage(app: AppDataUsage) {
    var expanded by rememberSaveable(app.appId) { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column {
            SettingRow(
                headline = app.appName ?: stringResource(Res.string.activity_removed_app),
                supporting = trafficLine(app.total),
                trailing = {
                    Icon(
                        if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = stringResource(if (expanded) Res.string.data_usage_hide_sites else Res.string.data_usage_show_sites),
                    )
                },
                onClick = { expanded = !expanded },
            )
            if (expanded) {
                app.byDestination.forEach { (destination, traffic) ->
                    InsetDivider()
                    SettingRow(
                        headline = when (destination) {
                            is Destination.Website -> destination.domain
                            Destination.AnyWebsite -> stringResource(Res.string.data_usage_any_website)
                            Destination.LocalNetwork -> stringResource(Res.string.data_usage_local_network)
                        },
                        supporting = listOfNotNull(
                            trafficLine(traffic),
                            if (destination == Destination.AnyWebsite) stringResource(Res.string.data_usage_legacy) else null,
                        ).joinToString("\n"),
                    )
                }
            }
        }
    }
}

/** "1.2 KB sent · 340 KB received · 12 requests", plus the mobile-data share when there is one. */
@Composable
private fun trafficLine(traffic: Traffic): String = listOfNotNull(
    stringResource(Res.string.data_usage_sent, bytesLabel(traffic.sentBytes)),
    stringResource(Res.string.data_usage_received, bytesLabel(traffic.receivedBytes)),
    pluralStringResource(Res.plurals.data_usage_requests, traffic.requests.toInt(), traffic.requests.toInt()),
    if (traffic.mobileBytes > 0) stringResource(Res.string.data_usage_mobile, bytesLabel(traffic.mobileBytes)) else null,
).joinToString(" · ")

/** Bytes in decimal units: 999 B, 1.5 KB, 2.3 MB. */
fun bytesLabel(bytes: Long): String = when {
    bytes >= 1_000_000 -> "${decimal(bytes / 1_000_000.0, 1)} MB"
    bytes >= 1_000 -> "${decimal(bytes / 1_000.0, 1)} KB"
    else -> "$bytes B"
}

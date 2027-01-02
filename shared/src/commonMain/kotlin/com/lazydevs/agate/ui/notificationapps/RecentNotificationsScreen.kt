package com.lazydevs.agate.ui.notificationapps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lazydevs.agate.notifications.Decision
import com.lazydevs.agate.notifications.RecentNotification
import com.lazydevs.agate.res.*
import com.lazydevs.agate.ui.components.AgateTopBar
import com.lazydevs.agate.ui.components.Hint
import com.lazydevs.agate.ui.components.SettingRow
import com.lazydevs.agate.util.formatDateTime
import org.jetbrains.compose.resources.stringResource

private enum class Shown { All, Sent, NotSent }

/**
 * The latest notifications from every app and what happened to each: sent to the watch, or held
 * back and why. Tapping one opens that app's notification settings.
 */
@Composable
fun RecentNotificationsScreen(
    notifications: List<RecentNotification>?,
    appNames: Map<String, String>,
    onBack: () -> Unit,
    onAppClick: (packageName: String) -> Unit,
) {
    var shown by rememberSaveable { mutableStateOf(Shown.All) }
    Scaffold(topBar = { AgateTopBar(stringResource(Res.string.recent_notifications_title), onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (notifications == null) return@LazyColumn
            item { Hint(stringResource(if (notifications.isEmpty()) Res.string.recent_notifications_empty else Res.string.recent_notifications_intro)) }
            if (notifications.isEmpty()) return@LazyColumn
            item {
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(shown == Shown.All, onClick = { shown = Shown.All }, label = { Text(stringResource(Res.string.recent_notifications_all)) })
                    FilterChip(shown == Shown.Sent, onClick = { shown = Shown.Sent }, label = { Text(stringResource(Res.string.notif_decision_sent)) })
                    FilterChip(shown == Shown.NotSent, onClick = { shown = Shown.NotSent }, label = { Text(stringResource(Res.string.recent_notifications_not_sent)) })
                }
            }
            val list = notifications.filter {
                when (shown) {
                    Shown.All -> true
                    Shown.Sent -> it.decision == Decision.Sent
                    Shown.NotSent -> it.decision != Decision.Sent
                }
            }
            items(list.size, key = { "${list[it].packageName}:${list[it].timestamp}:$it" }) { i ->
                val n = list[i]
                SettingRow(
                    headline = (n.title?.takeIf { it.isNotBlank() } ?: n.body?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.app_detail_recent_no_text)).lineSequence().first(),
                    supporting = listOfNotNull(
                        appNames[n.packageName] ?: n.packageName,
                        formatDateTime(n.timestamp),
                        stringResource(n.decision.label()),
                    ).joinToString(" · "),
                    onClick = { onAppClick(n.packageName) }.takeIf { n.packageName.isNotEmpty() },
                )
            }
        }
    }
}

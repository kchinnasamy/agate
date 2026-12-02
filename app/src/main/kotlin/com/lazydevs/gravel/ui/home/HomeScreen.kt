package com.lazydevs.gravel.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Battery0Bar
import androidx.compose.material.icons.outlined.Battery1Bar
import androidx.compose.material.icons.outlined.Battery2Bar
import androidx.compose.material.icons.outlined.Battery3Bar
import androidx.compose.material.icons.outlined.Battery4Bar
import androidx.compose.material.icons.outlined.Battery5Bar
import androidx.compose.material.icons.outlined.Battery6Bar
import androidx.compose.material.icons.outlined.BatteryFull
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.R
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.NavRow
import com.lazydevs.gravel.ui.components.ScreenPadding
import com.lazydevs.gravel.ui.components.SectionHeader
import com.lazydevs.gravel.ui.components.SettingRow
import com.lazydevs.gravel.ui.theme.GravelColors
import com.lazydevs.gravel.ui.theme.GravelTheme

/** Stateless screen: renders [HomeState], reports intents via callbacks. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeState,
    onManageWatches: () -> Unit,
    onManageApps: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onGrantNotifications: () -> Unit,
    onManageNotifications: () -> Unit,
    onSendTestNotification: () -> Unit,
    onGrantCalendar: () -> Unit,
    onManageCalendar: () -> Unit,
    onEnableDictation: () -> Unit,
    onGrantCalls: () -> Unit,
    onGrantWeather: () -> Unit = {},
    onOpenWeather: () -> Unit = {},
    version: String = "",
) {
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = { GravelTopBar(stringResource(R.string.app_name), scrollBehavior = scroll) },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = ScreenPadding) {
            item { WatchHero(state.watch, onManageWatches, onManageApps) }
            item { SectionHeader(stringResource(R.string.home_section_phone_access)) }
            item {
                val ready = listOf(state.notificationsGranted, state.calendarGranted, state.callsGranted, state.dictationActive, state.weatherGranted).count { it }
                AccessProgress(ready, total = 5)
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column {
                        CapabilityRow(
                            icon = Icons.Outlined.Notifications,
                            title = stringResource(R.string.capability_notifications_title),
                            granted = state.notificationsGranted,
                            offText = stringResource(R.string.capability_notifications_description),
                            onText = stringResource(R.string.capability_notifications_granted_hint),
                            onGrant = onGrantNotifications,
                            onOpen = onManageNotifications,
                            extra = {
                                IconButton(onClick = onSendTestNotification) {
                                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = stringResource(R.string.action_send_test))
                                }
                            },
                        )
                        InsetDivider()
                        CapabilityRow(
                            icon = Icons.Outlined.CalendarMonth,
                            title = stringResource(R.string.capability_calendar_title),
                            granted = state.calendarGranted,
                            offText = stringResource(R.string.capability_calendar_description),
                            onText = stringResource(R.string.capability_calendar_granted_hint),
                            onGrant = onGrantCalendar,
                            onOpen = onManageCalendar,
                        )
                        InsetDivider()
                        CapabilityRow(
                            icon = Icons.Outlined.Call,
                            title = stringResource(R.string.capability_calls_title),
                            granted = state.callsGranted,
                            offText = stringResource(R.string.capability_calls_description),
                            onText = stringResource(R.string.capability_granted),
                            onGrant = onGrantCalls,
                        )
                        InsetDivider()
                        CapabilityRow(
                            icon = Icons.Outlined.Mic,
                            title = stringResource(R.string.capability_dictation_title),
                            granted = state.dictationActive,
                            offText = stringResource(R.string.capability_dictation_description),
                            onText = stringResource(R.string.capability_dictation_active),
                            grantLabel = stringResource(R.string.action_enable),
                            onGrant = onEnableDictation,
                        )
                        InsetDivider()
                        CapabilityRow(
                            icon = Icons.Outlined.WbSunny,
                            title = stringResource(R.string.capability_weather_title),
                            granted = state.weatherGranted,
                            offText = stringResource(R.string.capability_weather_description),
                            onText = state.weatherSummary ?: stringResource(R.string.capability_weather_granted_hint),
                            onGrant = onGrantWeather,
                            onOpen = onOpenWeather,
                        )
                    }
                }
            }
            item { SectionHeader(stringResource(R.string.home_section_more)) }
            item {
                Card(Modifier.fillMaxWidth()) {
                    NavRow(
                        headline = stringResource(R.string.home_developer_title),
                        supporting = stringResource(R.string.home_developer_description),
                        icon = Icons.Outlined.Code,
                        onClick = onOpenDeveloper,
                    )
                }
            }
            if (version.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.home_version, version),
                        Modifier.fillMaxWidth().padding(top = 24.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun InsetDivider() = HorizontalDivider(Modifier.padding(start = 56.dp))

@Composable
private fun WatchHero(status: WatchStatus, onManage: () -> Unit, onApps: () -> Unit) {
    AnimatedContent(
        targetState = status,
        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.96f)).togetherWith(fadeOut()) },
        contentKey = { it::class },
        label = "hero",
    ) { st ->
        if (st is WatchStatus.None) WelcomeCard(onManage) else ConnectedCard(st, onManage, onApps)
    }
}

@Composable
private fun WelcomeCard(onPair: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(88.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Watch, contentDescription = null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onPrimary)
            }
            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.home_welcome_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.home_welcome_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Button(onClick = onPair, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Bluetooth, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_pair_watch))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.home_welcome_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ConnectedCard(status: WatchStatus, onManage: () -> Unit, onApps: () -> Unit) {
    val connected = status is WatchStatus.Connected
    val title = when (status) {
        is WatchStatus.Paired -> pluralStringResource(R.plurals.home_watch_paired_title, status.count, status.count)
        WatchStatus.Connecting -> stringResource(R.string.home_watch_connecting_title)
        is WatchStatus.Connected -> status.names.joinToString()
        WatchStatus.None -> ""
    }
    val subtitle = when (status) {
        is WatchStatus.Paired -> stringResource(R.string.home_watch_disconnected_sub)
        WatchStatus.Connecting -> stringResource(R.string.home_watch_connecting_sub)
        is WatchStatus.Connected -> stringResource(R.string.home_watch_connected_sub)
        WatchStatus.None -> ""
    }
    val dot = when (status) {
        is WatchStatus.Connected -> GravelColors.connected
        WatchStatus.Connecting -> GravelColors.attention
        else -> MaterialTheme.colorScheme.outline
    }
    Card(
        Modifier.fillMaxWidth().animateContentSize(),
        colors = CardDefaults.cardColors(
            containerColor = if (connected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(56.dp).background(
                        if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        CircleShape,
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.Watch, contentDescription = null, modifier = Modifier.size(30.dp),
                        tint = if (connected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).background(dot, CircleShape))
                        Spacer(Modifier.width(6.dp))
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (status is WatchStatus.Connected && status.battery != null) {
                            Spacer(Modifier.width(10.dp))
                            Icon(batteryIcon(status.battery), contentDescription = null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(2.dp))
                            Text(
                                stringResource(R.string.home_battery, status.battery).substringAfter(' '),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onApps) {
                    Icon(Icons.Outlined.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.home_apps_title))
                }
                OutlinedButton(onClick = onManage) { Text(stringResource(R.string.action_manage)) }
            }
        }
    }
}

private fun batteryIcon(level: Int): ImageVector = when {
    level >= 95 -> Icons.Outlined.BatteryFull
    level >= 80 -> Icons.Outlined.Battery6Bar
    level >= 65 -> Icons.Outlined.Battery5Bar
    level >= 50 -> Icons.Outlined.Battery4Bar
    level >= 35 -> Icons.Outlined.Battery3Bar
    level >= 20 -> Icons.Outlined.Battery2Bar
    level >= 10 -> Icons.Outlined.Battery1Bar
    else -> Icons.Outlined.Battery0Bar
}

@Composable
private fun AccessProgress(ready: Int, total: Int) {
    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)) {
        Text(
            if (ready == total) stringResource(R.string.home_access_all_set) else pluralStringResource(R.plurals.home_access_progress, ready, ready, total),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { ready.toFloat() / total },
            modifier = Modifier.fillMaxWidth(),
            color = if (ready == total) GravelColors.connected else MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun CapabilityRow(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    offText: String,
    onText: String,
    onGrant: () -> Unit,
    grantLabel: String = stringResource(R.string.action_grant),
    onOpen: (() -> Unit)? = null,
    extra: (@Composable () -> Unit)? = null,
) {
    Column {
        SettingRow(
            headline = title,
            supporting = if (granted) onText else offText,
            icon = icon,
            onClick = if (granted) onOpen else null,
            trailing = if (!granted) null else {
                {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        extra?.invoke()
                        if (onOpen != null) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = GravelColors.connected)
                        }
                    }
                }
            },
        )
        if (!granted) {
            Row(Modifier.fillMaxWidth().padding(start = 56.dp, end = 16.dp, bottom = 12.dp), horizontalArrangement = Arrangement.Start) {
                FilledTonalButton(onClick = onGrant) { Text(grantLabel) }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreviewConnected() = GravelTheme {
    HomeScreen(
        state = HomeState(WatchStatus.Connected(listOf("Pebble 7DA1"), battery = 72), notificationsGranted = true),
        onManageWatches = {}, onManageApps = {}, onOpenDeveloper = {}, onGrantNotifications = {}, onManageNotifications = {}, onSendTestNotification = {},
        onGrantCalendar = {}, onManageCalendar = {}, onEnableDictation = {}, onGrantCalls = {}, version = "0.1.0",
    )
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreviewSearching() = GravelTheme {
    HomeScreen(
        state = HomeState(), onManageWatches = {}, onManageApps = {}, onOpenDeveloper = {}, onGrantNotifications = {}, onManageNotifications = {},
        onSendTestNotification = {}, onGrantCalendar = {}, onManageCalendar = {}, onEnableDictation = {},
        onGrantCalls = {},
    )
}

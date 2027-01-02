package com.lazydevs.agate.ui.home

import org.jetbrains.compose.resources.StringResource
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
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lazydevs.agate.res.*
import com.lazydevs.agate.ui.components.AgateTopBar
import com.lazydevs.agate.ui.components.InsetDivider
import com.lazydevs.agate.ui.components.NavRow
import com.lazydevs.agate.ui.components.ScreenPadding
import com.lazydevs.agate.ui.components.SectionHeader
import com.lazydevs.agate.ui.components.SettingRow
import com.lazydevs.agate.ui.theme.AgateColors
import com.lazydevs.agate.ui.theme.AgateTheme

enum class HomeTab(val label: StringResource, val title: StringResource, val icon: ImageVector) {
    Watch(Res.string.tab_watch, Res.string.app_name, Icons.Outlined.Watch),
    Apps(Res.string.tab_apps, Res.string.apps_title, Icons.Outlined.Apps),
    Phone(Res.string.tab_phone, Res.string.home_section_phone_access, Icons.Outlined.PhoneAndroid),
    More(Res.string.tab_more, Res.string.home_section_more, Icons.Outlined.MoreHoriz),
}

/** Stateless shell: four short tabs instead of one long page. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeState,
    onManageWatches: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFirmware: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenBattery: () -> Unit = {},
    onOpenDeveloper: () -> Unit,
    onOpenSource: () -> Unit,
    onOpenWhatsNew: () -> Unit = {},
    /** False hides the developer connection from the More tab's description (iOS). */
    developerConnection: Boolean = true,
    onGrantNotifications: () -> Unit,
    onManageNotifications: () -> Unit,
    onSendTestNotification: () -> Unit,
    onGrantCalendar: () -> Unit,
    onManageCalendar: () -> Unit,
    onEnableDictation: () -> Unit,
    onOpenDictation: () -> Unit = {},
    onGrantCalls: () -> Unit,
    onGrantWeather: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenCalls: () -> Unit,
    appsTab: @Composable () -> Unit,
    version: String = "",
    onGrantBluetooth: () -> Unit = {},
    onGrantWeatherBackground: () -> Unit = {},
    onSearch: () -> Unit = {},
    onLinkCompanion: () -> Unit = {},
) {
    var tab by rememberSaveable { mutableStateOf(HomeTab.Watch) }
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            AgateTopBar(stringResource(tab.title), scrollBehavior = scroll) {
                IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, contentDescription = stringResource(Res.string.search_title)) }
            }
        },
        bottomBar = {
            NavigationBar {
                HomeTab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(stringResource(t.label)) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                HomeTab.Watch -> WatchTab(state, onManageWatches, onOpenSettings, onOpenFirmware, onOpenHealth, onOpenBattery, onPair = onManageWatches, onGrantBluetooth = onGrantBluetooth)
                HomeTab.Apps -> appsTab()
                HomeTab.Phone -> PhoneTab(
                    state, onGrantNotifications, onManageNotifications, onSendTestNotification,
                    onGrantCalendar, onManageCalendar, onEnableDictation, onOpenDictation, onGrantCalls, onGrantWeather, onOpenWeather, onOpenCalls,
                    onGrantWeatherBackground, onLinkCompanion,
                )
                HomeTab.More -> MoreTab(version, developerConnection, onOpenDeveloper, onOpenSource, onOpenWhatsNew)
            }
        }
    }
}

@Composable
private fun WatchTab(
    state: HomeState, onManage: () -> Unit, onSettings: () -> Unit, onFirmware: () -> Unit, onHealth: () -> Unit,
    onBattery: () -> Unit, onPair: () -> Unit, onGrantBluetooth: () -> Unit,
) {
    val connected = state.watch is WatchStatus.Connected
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!state.bluetoothGranted) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    CapabilityRow(
                        icon = Icons.Outlined.Bluetooth,
                        title = stringResource(Res.string.capability_bluetooth_title),
                        granted = false,
                        offText = stringResource(Res.string.capability_bluetooth_description),
                        onText = "",
                        onGrant = onGrantBluetooth,
                    )
                }
            }
        }
        item { WatchHero(state.watch, state.bluetoothGranted, onPair) }
        if (state.otherCompanions.isNotEmpty()) {
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(Res.string.home_other_companions_title), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(Res.string.home_other_companions_body, state.otherCompanions.joinToString()),
                            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
        state.firmwareAvailable?.let { version ->
            item {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                    NavRow(
                        stringResource(if (state.firmwareNeeded) Res.string.home_firmware_needed else Res.string.home_firmware_available, version),
                        onFirmware, icon = Icons.Outlined.SystemUpdate,
                        supporting = stringResource(Res.string.home_firmware_available_hint),
                    )
                }
            }
        }
        if (state.watch !is WatchStatus.None) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column {
                        NavRow(stringResource(Res.string.home_manage_watches), onManage, icon = Icons.Outlined.Bluetooth,
                            supporting = stringResource(Res.string.home_manage_watches_hint))
                        InsetDivider()
                        NavRow(stringResource(Res.string.action_watch_settings), onSettings, icon = Icons.Outlined.Tune,
                            supporting = stringResource(Res.string.home_watch_settings_hint), enabled = connected)
                        InsetDivider()
                        NavRow(stringResource(Res.string.action_firmware), onFirmware, icon = Icons.Outlined.SystemUpdate,
                            supporting = stringResource(Res.string.home_firmware_hint), enabled = connected)
                        InsetDivider()
                        NavRow(stringResource(Res.string.home_health), onHealth, icon = Icons.Outlined.MonitorHeart,
                            supporting = stringResource(Res.string.home_health_hint))
                        InsetDivider()
                        NavRow(stringResource(Res.string.home_battery_row), onBattery, icon = Icons.Outlined.BatteryFull,
                            supporting = stringResource(Res.string.home_battery_hint))
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneTab(
    state: HomeState,
    onGrantNotifications: () -> Unit,
    onManageNotifications: () -> Unit,
    onSendTestNotification: () -> Unit,
    onGrantCalendar: () -> Unit,
    onManageCalendar: () -> Unit,
    onEnableDictation: () -> Unit,
    onOpenDictation: () -> Unit = {},
    onGrantCalls: () -> Unit,
    onGrantWeather: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenCalls: () -> Unit,
    onGrantWeatherBackground: () -> Unit = {},
    onLinkCompanion: () -> Unit = {},
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding) {
        item {
            val rows = listOfNotNull(state.notificationsGranted, state.calendarGranted, state.callsGranted, state.dictationActive.takeIf { state.dictationSupported }, state.weatherGranted)
            AccessProgress(rows.count { it }, total = rows.size)
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column {
                    CapabilityRow(
                        icon = Icons.Outlined.Notifications,
                        title = stringResource(Res.string.capability_notifications_title),
                        granted = state.notificationsGranted,
                        offText = stringResource(Res.string.capability_notifications_description),
                        onText = stringResource(Res.string.capability_notifications_granted_hint),
                        onGrant = onGrantNotifications,
                        onOpen = onManageNotifications,
                        extra = if (state.canSendTestNotification) {
                            {
                                IconButton(onClick = onSendTestNotification) {
                                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = stringResource(Res.string.action_send_test))
                                }
                            }
                        } else null,
                    )
                    InsetDivider()
                    CapabilityRow(
                        icon = Icons.Outlined.CalendarMonth,
                        title = stringResource(Res.string.capability_calendar_title),
                        granted = state.calendarGranted,
                        offText = stringResource(Res.string.capability_calendar_description),
                        onText = stringResource(Res.string.capability_calendar_granted_hint),
                        onGrant = onGrantCalendar,
                        onOpen = onManageCalendar,
                    )
                    InsetDivider()
                    CapabilityRow(
                        icon = Icons.Outlined.Call,
                        title = stringResource(Res.string.capability_calls_title),
                        granted = state.callsGranted,
                        offText = stringResource(Res.string.capability_calls_description),
                        onText = stringResource(Res.string.capability_calls_granted_hint),
                        onGrant = onGrantCalls,
                        onOpen = onOpenCalls,
                    )
                    if (state.callsGranted && !state.companionLinked) {
                        Column(Modifier.fillMaxWidth().padding(start = 56.dp, end = 16.dp, bottom = 12.dp)) {
                            Text(
                                stringResource(Res.string.capability_calls_link_hint),
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FilledTonalButton(onClick = onLinkCompanion, Modifier.padding(top = 8.dp)) { Text(stringResource(Res.string.action_link_watch)) }
                        }
                    }
                    if (state.dictationSupported) {
                        InsetDivider()
                        CapabilityRow(
                            icon = Icons.Outlined.Mic,
                            title = stringResource(Res.string.capability_dictation_title),
                            granted = state.dictationActive,
                            offText = stringResource(Res.string.capability_dictation_description),
                            onText = stringResource(Res.string.capability_dictation_active),
                            grantLabel = stringResource(Res.string.action_enable),
                            onGrant = onEnableDictation,
                            onOpen = onOpenDictation,
                        )
                    }
                    InsetDivider()
                    CapabilityRow(
                        icon = Icons.Outlined.WbSunny,
                        title = stringResource(Res.string.capability_weather_title),
                        granted = state.weatherGranted,
                        offText = stringResource(Res.string.capability_weather_description),
                        onText = state.weatherSummary ?: stringResource(Res.string.capability_weather_granted_hint),
                        onGrant = onGrantWeather,
                        onOpen = onOpenWeather,
                    )
                    if (state.weatherGranted && !state.weatherBackgroundGranted) {
                        BackgroundLocationStep(onGrantWeatherBackground)
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreTab(version: String, developerConnection: Boolean, onOpenDeveloper: () -> Unit, onOpenSource: () -> Unit, onOpenWhatsNew: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(Modifier.fillMaxWidth()) {
                NavRow(
                    headline = stringResource(Res.string.home_developer_title),
                    supporting = stringResource(if (developerConnection) Res.string.home_developer_description else Res.string.home_developer_description_logs),
                    icon = Icons.Outlined.Code,
                    onClick = onOpenDeveloper,
                )
            }
        }
        item { SectionHeader(stringResource(Res.string.support_title)) }
        item { SupportCard() }
        item { SectionHeader(stringResource(Res.string.about_title)) }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column {
                    SettingRow(
                        headline = stringResource(Res.string.about_version, version),
                        supporting = stringResource(Res.string.about_license),
                        icon = Icons.Outlined.Info,
                    )
                    InsetDivider()
                    NavRow(stringResource(Res.string.whats_new_title), onOpenWhatsNew, icon = Icons.Outlined.NewReleases,
                        supporting = stringResource(Res.string.whats_new_row_hint))
                    InsetDivider()
                    NavRow(stringResource(Res.string.about_source), onOpenSource, icon = Icons.Outlined.Code,
                        supporting = stringResource(Res.string.home_tagline))
                }
            }
        }
    }
}


@Composable
private fun WatchHero(status: WatchStatus, bluetoothGranted: Boolean, onPair: () -> Unit) {
    AnimatedContent(
        targetState = status,
        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.96f)).togetherWith(fadeOut()) },
        contentKey = { it::class },
        label = "hero",
    ) { st ->
        if (st is WatchStatus.None) WelcomeCard(onPair) else ConnectedCard(st, bluetoothGranted)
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
            Text(stringResource(Res.string.home_welcome_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(Res.string.home_welcome_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Button(onClick = onPair, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Bluetooth, contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.action_pair_watch))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(Res.string.home_welcome_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ConnectedCard(status: WatchStatus, bluetoothGranted: Boolean = true) {
    val connected = status is WatchStatus.Connected
    val title = when (status) {
        is WatchStatus.Paired -> pluralStringResource(Res.plurals.home_watch_paired_title, status.count, status.count)
        WatchStatus.Connecting -> stringResource(Res.string.home_watch_connecting_title)
        is WatchStatus.Connected -> status.names.joinToString()
        WatchStatus.None -> ""
    }
    val subtitle = when {
        !bluetoothGranted -> stringResource(Res.string.home_watch_no_bluetooth_sub)
        status is WatchStatus.Paired && status.pairingLost -> stringResource(Res.string.home_watch_pairing_lost_sub)
        else -> when (status) {
        is WatchStatus.Paired -> stringResource(Res.string.home_watch_disconnected_sub)
        WatchStatus.Connecting -> stringResource(Res.string.home_watch_connecting_sub)
        is WatchStatus.Connected -> stringResource(Res.string.home_watch_connected_sub)
        WatchStatus.None -> ""
        }
    }
    val dot = when (status) {
        is WatchStatus.Connected -> AgateColors.connected
        WatchStatus.Connecting -> AgateColors.attention
        is WatchStatus.Paired -> if (status.pairingLost) AgateColors.attention else MaterialTheme.colorScheme.outline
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
                            Icon(batteryIcon(status.battery!!), contentDescription = null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(2.dp))
                            Text(
                                stringResource(Res.string.home_battery, status.battery!!).substringAfter(' '),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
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
            if (ready == total) stringResource(Res.string.home_access_all_set) else pluralStringResource(Res.plurals.home_access_progress, ready, ready, total),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { ready.toFloat() / total },
            modifier = Modifier.fillMaxWidth(),
            color = if (ready == total) AgateColors.connected else MaterialTheme.colorScheme.primary,
        )
    }
}

/** Second location step: Android grants "all the time" separately, and only from Settings on recent versions. */
@Composable
private fun BackgroundLocationStep(onGrant: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 56.dp, end = 16.dp, bottom = 12.dp)) {
        Text(
            stringResource(Res.string.capability_weather_background_hint),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FilledTonalButton(onClick = onGrant, Modifier.padding(top = 8.dp)) { Text(stringResource(Res.string.action_allow_background)) }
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
    grantLabel: String = stringResource(Res.string.action_grant),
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
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = AgateColors.connected)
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
private fun HomeScreenPreviewConnected() = AgateTheme {
    HomeScreen(
        state = HomeState(WatchStatus.Connected(listOf("Pebble 7DA1"), battery = 72), notificationsGranted = true),
        onManageWatches = {}, onOpenSettings = {}, onOpenFirmware = {}, onOpenHealth = {}, onOpenDeveloper = {}, onOpenSource = {},
        onGrantNotifications = {}, onManageNotifications = {}, onSendTestNotification = {}, onGrantCalendar = {}, onManageCalendar = {},
        onEnableDictation = {}, onGrantCalls = {}, onGrantWeather = {}, onOpenWeather = {}, onOpenCalls = {}, appsTab = {}, version = "0.1.0",
    )
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreviewWelcome() = AgateTheme {
    HomeScreen(
        state = HomeState(),
        onManageWatches = {}, onOpenSettings = {}, onOpenFirmware = {}, onOpenHealth = {}, onOpenDeveloper = {}, onOpenSource = {},
        onGrantNotifications = {}, onManageNotifications = {}, onSendTestNotification = {}, onGrantCalendar = {}, onManageCalendar = {},
        onEnableDictation = {}, onGrantCalls = {}, onGrantWeather = {}, onOpenWeather = {}, onOpenCalls = {}, appsTab = {},
    )
}

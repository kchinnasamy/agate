package com.lazydevs.gravel.ui.settings

import org.jetbrains.compose.resources.StringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material.icons.outlined.RestartAlt
import com.lazydevs.gravel.res.*
import com.lazydevs.gravel.settings.ColorPreset
import com.lazydevs.gravel.settings.PrefRow
import com.lazydevs.gravel.ui.components.ChoiceDialog
import com.lazydevs.gravel.ui.components.ChoiceItem
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.SectionHeader
import com.lazydevs.gravel.ui.components.NavRow
import com.lazydevs.gravel.ui.components.SettingRow
import com.lazydevs.gravel.ui.components.SwitchRow

/** Order and heading of the groups the watch preferences are shown in. */
internal enum class PrefGroup(val title: StringResource) {
    QuickLaunch(Res.string.ws_group_quick_launch),
    Display(Res.string.ws_group_display),
    Notifications(Res.string.ws_group_notifications),
    QuietTime(Res.string.ws_group_quiet),
    Timeline(Res.string.ws_group_timeline),
    Music(Res.string.ws_group_music),
    Vibration(Res.string.ws_group_vibration),
    Other(Res.string.ws_group_other),
}

internal fun groupFor(id: String): PrefGroup = when {
    id.startsWith("ql") -> PrefGroup.QuickLaunch
    id.startsWith("notif") -> PrefGroup.Notifications
    id.startsWith("dnd") -> PrefGroup.QuietTime
    id.startsWith("light") || id.startsWith("display") || id == "systemTextSize" ||
        id.startsWith("backlight") || id.startsWith("ambient") || id.startsWith("motion") || id.startsWith("touch") ||
        id.startsWith("darkMode") || id.startsWith("theme") || id.startsWith("menu") || id.startsWith("leftHanded") || id.startsWith("legacyApp") -> PrefGroup.Display
    id.startsWith("timeline") -> PrefGroup.Timeline
    id.startsWith("music") -> PrefGroup.Music
    id.contains("vibe", ignoreCase = true) -> PrefGroup.Vibration
    else -> PrefGroup.Other
}

private const val VIBE_NOTIFICATIONS = "vibe:notifications"
private const val VIBE_CALENDAR = "vibe:calendar"

@Composable
fun WatchSettingsScreen(
    state: WatchSettingsState,
    onBack: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onChoice: (String, Int) -> Unit,
    onNumber: (String, Long) -> Unit,
    onColor: (String, UInt) -> Unit,
    onNotificationVibe: (String?) -> Unit,
    onCalendarVibe: (String?) -> Unit,
    onOpenVibePatterns: () -> Unit = {},
    onOpenLanguage: () -> Unit = {},
    onShortcut: (String, String?) -> Unit = { _, _ -> },
    onSchedule: (String, Int, Int, Int, Int) -> Unit = { _, _, _, _, _ -> },
    onReset: () -> Unit = {},
    onNotifyFullCharge: (Boolean) -> Unit = {},
) {
    var dialogFor by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(Res.string.watch_settings_reset_confirm)) },
            text = { Text(stringResource(Res.string.watch_settings_reset_hint)) },
            confirmButton = { TextButton(onClick = { confirmReset = false; onReset() }) { Text(stringResource(Res.string.action_reset)) } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(Res.string.action_cancel)) } },
        )
    }
    val defaultLabel = stringResource(Res.string.watch_settings_vibe_default)
    val vibeItems = listOf(ChoiceItem<String?>(null, defaultLabel)) + state.vibes.patterns.map { ChoiceItem<String?>(it, it) }
    when (val d = dialogFor) {
        null -> Unit
        VIBE_NOTIFICATIONS -> ChoiceDialog(stringResource(Res.string.watch_settings_vibe_notifications), vibeItems, state.vibes.notification, onNotificationVibe) { dialogFor = null }
        VIBE_CALENDAR -> ChoiceDialog(stringResource(Res.string.watch_settings_vibe_calendar), vibeItems, state.vibes.calendar, onCalendarVibe) { dialogFor = null }
        else -> when (val p = state.prefs.firstOrNull { it.id == d }) {
            is PrefRow.Choice -> ChoiceDialog(p.name, p.options.map { ChoiceItem(it.code, it.label) }, p.selected, { onChoice(p.id, it) }) { dialogFor = null }
            is PrefRow.Color -> ColorDialog(p.name, p.rgb, p.presets, { onColor(p.id, it) }) { dialogFor = null }
            is PrefRow.Shortcut -> ChoiceDialog(p.name, p.options.map { ChoiceItem(it.uuid, it.label) }, p.selected, { onShortcut(p.id, it) }) { dialogFor = null }
            is PrefRow.Schedule -> ScheduleDialog(p, { f, fm, t, tm -> onSchedule(p.id, f, fm, t, tm) }) { dialogFor = null }
            else -> dialogFor = null
        }
    }
    val grouped = state.prefs.groupBy { groupFor(it.id) }
    Scaffold(topBar = { GravelTopBar(stringResource(Res.string.watch_settings_title), onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            item { SectionHeader(stringResource(Res.string.ws_group_phone)) }
            item {
                SwitchRow(
                    headline = stringResource(Res.string.alert_full_charge),
                    supporting = stringResource(Res.string.alert_full_charge_hint),
                    checked = state.notifyFullCharge, onCheckedChange = onNotifyFullCharge,
                )
            }
            item { SectionHeader(stringResource(Res.string.watch_settings_vibration)) }
            item {
                SettingRow(
                    headline = stringResource(Res.string.watch_settings_vibe_notifications),
                    supporting = state.vibes.notification ?: defaultLabel,
                    onClick = { dialogFor = VIBE_NOTIFICATIONS },
                )
            }
            item {
                SettingRow(
                    headline = stringResource(Res.string.watch_settings_vibe_calendar),
                    supporting = state.vibes.calendar ?: defaultLabel,
                    onClick = { dialogFor = VIBE_CALENDAR },
                )
            }
            item {
                NavRow(
                    stringResource(Res.string.vibe_patterns_title), onOpenVibePatterns,
                    supporting = stringResource(Res.string.vibe_patterns_summary, state.vibes.details.size, state.vibes.details.count { !it.bundled }),
                )
            }
            item { SectionHeader(stringResource(Res.string.language_title)) }
            item { NavRow(stringResource(Res.string.language_packs), onOpenLanguage, supporting = stringResource(Res.string.language_summary)) }
            PrefGroup.entries.forEach { group ->
                val rows = grouped[group] ?: return@forEach
                item(key = "group:$group") { SectionHeader(stringResource(group.title)) }
                items(rows.size, key = { rows[it].id }) { i ->
                    when (val p = rows[i]) {
                        is PrefRow.Toggle -> SwitchRow(p.name, p.value, { onToggle(p.id, it) })
                        is PrefRow.Choice -> SettingRow(
                            headline = p.name,
                            supporting = p.options.firstOrNull { it.code == p.selected }?.label,
                            onClick = { dialogFor = p.id },
                        )
                        is PrefRow.Number -> NumberRow(p, onNumber)
                        is PrefRow.Color -> SettingRow(
                            headline = p.name,
                            onClick = { dialogFor = p.id },
                            trailing = { Swatch(p.rgb, selected = false, size = 28.dp) },
                        )
                        is PrefRow.Shortcut -> SettingRow(
                            headline = p.name,
                            supporting = p.options.firstOrNull { it.uuid == p.selected }?.label ?: p.options.firstOrNull()?.label,
                            onClick = { dialogFor = p.id },
                        )
                        is PrefRow.Schedule -> SettingRow(headline = p.name, supporting = p.label(), onClick = { dialogFor = p.id })
                    }
                }
            }
            if (state.prefs.isNotEmpty()) {
                item(key = "reset") {
                    SettingRow(
                        headline = stringResource(Res.string.watch_settings_reset),
                        supporting = stringResource(Res.string.watch_settings_reset_hint),
                        icon = Icons.Outlined.RestartAlt,
                        onClick = { confirmReset = true },
                    )
                }
            }
            if (!state.loading && state.prefs.isEmpty()) {
                item { Hint(stringResource(Res.string.watch_settings_empty)) }
            }
        }
    }
}

@Composable
private fun NumberRow(p: PrefRow.Number, onNumber: (String, Long) -> Unit) {
    var value by remember(p.id, p.value) { mutableFloatStateOf(p.value.toFloat()) }
    Column {
        SettingRow(headline = p.name, supporting = formatNumber(p, value.toLong()))
        Slider(
            value = value,
            onValueChange = { value = it },
            onValueChangeFinished = { onNumber(p.id, value.toLong()) },
            valueRange = p.min.toFloat()..p.max.toFloat(),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

/** Minutes-since-midnight prefs (sunrise/sunset) read better as a clock time. */
internal fun formatNumber(p: PrefRow.Number, value: Long): String =
    if (p.id.endsWith("Minute") && p.max == 1439) "${(value / 60).toString().padStart(2, '0')}:${(value % 60).toString().padStart(2, '0')}"
    else "$value ${p.unit}".trim()

@Composable
private fun Swatch(rgb: UInt, selected: Boolean, size: androidx.compose.ui.unit.Dp, onClick: (() -> Unit)? = null) {
    var m = Modifier
        .size(size)
        .background(Color(0xFF000000L or (rgb and 0xFFFFFFu).toLong()), CircleShape)
        .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Box(m)
}

@Composable
private fun ColorDialog(title: String, current: UInt, presets: List<ColorPreset>, onPick: (UInt) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                presets.forEach { preset ->
                    val selected = preset.rgb == (current and 0xFFFFFFu)
                    SettingRow(
                        headline = preset.label,
                        leading = { Swatch(preset.rgb, selected = selected, size = 28.dp) },
                        trailing = if (selected) ({ Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }) else null,
                        onClick = { onPick(preset.rgb); onDismiss() },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

/** Start and end of a daily window, edited with two 24-hour time inputs. */
@Composable
private fun ScheduleDialog(p: PrefRow.Schedule, onSave: (Int, Int, Int, Int) -> Unit, onDismiss: () -> Unit) {
    val from = rememberTimePickerState(initialHour = p.fromHour, initialMinute = p.fromMinute, is24Hour = true)
    val to = rememberTimePickerState(initialHour = p.toHour, initialMinute = p.toMinute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(p.name) },
        text = {
            Column {
                Text(stringResource(Res.string.schedule_from), style = MaterialTheme.typography.labelLarge)
                TimeInput(state = from)
                Text(stringResource(Res.string.schedule_to), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                TimeInput(state = to)
                Text(stringResource(Res.string.schedule_overnight_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(from.hour, from.minute, to.hour, to.minute); onDismiss() }) { Text(stringResource(Res.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

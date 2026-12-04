package com.lazydevs.gravel.ui.notificationapps

import com.lazydevs.gravel.notifications.ChannelGroupRow
import com.lazydevs.gravel.notifications.ChannelRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lazydevs.gravel.notifications.MuteRule
import com.lazydevs.gravel.notifications.RuleField
import com.lazydevs.gravel.ui.components.SettingRow
import com.lazydevs.gravel.R
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.notifications.AppMute
import com.lazydevs.gravel.notifications.Decision
import com.lazydevs.gravel.ui.components.ChoiceDialog
import com.lazydevs.gravel.ui.components.ChoiceItem
import java.text.DateFormat
import java.util.Date
import com.lazydevs.gravel.ui.components.SectionHeader
import com.lazydevs.gravel.ui.components.SwitchRow
import com.lazydevs.gravel.ui.theme.GravelTheme

@Composable
fun AppDetailScreen(
    state: AppDetailState,
    onBack: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onChannelEnabledChange: (channelId: String, enabled: Boolean) -> Unit,
    onAllowDuplicatesChange: (Boolean) -> Unit,
    onSendImagesChange: (Boolean) -> Unit,
    onOnlyNotifiedChange: (Boolean) -> Unit,
    onAddRule: (MuteRule) -> Unit = {},
    onDeleteRule: (MuteRule) -> Unit = {},
    onMute: (MuteChoice) -> Unit = {},
    onVibePattern: (String?) -> Unit = {},
    onIcon: (String?) -> Unit = {},
    onColor: (String?) -> Unit = {},
) {
    var addingRule by remember { mutableStateOf(false) }
    if (addingRule) RuleDialog(onConfirm = onAddRule, onDismiss = { addingRule = false })
    var dialog by remember { mutableStateOf<String?>(null) }
    val watchDefault = stringResource(R.string.option_watch_default)
    val none = stringResource(R.string.option_none)
    when (dialog) {
        "mute" -> ChoiceDialog(
            stringResource(R.string.app_detail_mute),
            MuteChoice.entries.map { ChoiceItem(it, stringResource(it.label())) },
            state.currentMuteChoice(), { onMute(it) },
        ) { dialog = null }
        "vibe" -> ChoiceDialog(
            stringResource(R.string.app_detail_vibration),
            listOf(ChoiceItem<String?>(null, watchDefault)) + state.vibePatterns.map { ChoiceItem<String?>(it, it) },
            state.vibePattern, { onVibePattern(it) },
        ) { dialog = null }
        "icon" -> ChoiceDialog(
            stringResource(R.string.app_detail_icon),
            listOf(ChoiceItem<String?>(null, none)) + state.icons.map { ChoiceItem<String?>(it.code, it.label) },
            state.icon, { onIcon(it) },
        ) { dialog = null }
        "color" -> ChoiceDialog(
            stringResource(R.string.app_detail_color),
            listOf(ChoiceItem<String?>(null, none)) + state.colors.map { ChoiceItem<String?>(it.name, it.label) },
            state.color, { onColor(it) },
        ) { dialog = null }
    }
    Scaffold(topBar = { GravelTopBar(state.name.ifBlank { state.packageName }, onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                SwitchRow(
                    headline = stringResource(R.string.app_detail_send_to_watch),
                    leading = { AppIcon(state.packageName, size = 40.dp) },
                    checked = state.enabled,
                    onCheckedChange = onEnabledChange,
                )
            }
            item { HorizontalDivider(Modifier.padding(horizontal = 16.dp)) }
            item {
                SwitchRow(stringResource(R.string.app_detail_allow_duplicates), state.allowDuplicates, onAllowDuplicatesChange, enabled = state.enabled)
            }
            item {
                SwitchRow(stringResource(R.string.app_detail_send_images), state.sendImages, onSendImagesChange, enabled = state.enabled)
            }
            item {
                SettingRow(
                    headline = stringResource(R.string.app_detail_mute),
                    supporting = state.mutedUntil?.let { stringResource(R.string.app_detail_muted_until, DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it))) }
                        ?: stringResource(state.currentMuteChoice().label()),
                    onClick = { dialog = "mute" },
                )
            }
            item {
                SettingRow(headline = stringResource(R.string.app_detail_vibration), supporting = state.vibePattern ?: watchDefault, onClick = { dialog = "vibe" }, enabled = state.enabled)
            }
            item {
                SettingRow(
                    headline = stringResource(R.string.app_detail_icon),
                    supporting = state.icons.firstOrNull { it.code == state.icon }?.label ?: none,
                    onClick = { dialog = "icon" }, enabled = state.enabled,
                )
            }
            item {
                SettingRow(
                    headline = stringResource(R.string.app_detail_color),
                    supporting = state.colors.firstOrNull { it.name == state.color }?.label ?: none,
                    onClick = { dialog = "color" }, enabled = state.enabled,
                )
            }
            if (state.groups.isNotEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        SectionHeader(stringResource(R.string.app_detail_channels), Modifier.weight(1f))
                        Text(stringResource(R.string.app_detail_only_notified), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = state.onlyNotified, onCheckedChange = onOnlyNotifiedChange, modifier = Modifier.padding(top = 12.dp))
                    }
                }
                state.visibleGroups.forEach { group ->
                    if (state.visibleGroups.size > 1) {
                        item(key = "group:${group.id}") {
                            Text(
                                group.name ?: stringResource(R.string.app_detail_default_group),
                                Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(group.channels.size, key = { "ch:${group.id}:${group.channels[it].id}" }) { i ->
                        val ch = group.channels[i]
                        SwitchRow(
                            headline = ch.name,
                            supporting = if (ch.count > 0) pluralStringResource(R.plurals.notification_apps_recent_count, ch.count, ch.count) else null,
                            checked = ch.enabled,
                            enabled = state.enabled,
                            onCheckedChange = { onChannelEnabledChange(ch.id, it) },
                        )
                    }
                }
                if (state.visibleGroups.isEmpty()) {
                    item { Hint(stringResource(R.string.app_detail_no_notified_channels)) }
                }
            }
            item { SectionHeader(stringResource(R.string.app_detail_recent)) }
            if (state.recent.isEmpty()) {
                item { Hint(stringResource(R.string.app_detail_recent_empty)) }
            }
            items(state.recent.size, key = { "recent:${state.recent[it].timestamp}:$it" }) { i ->
                val n = state.recent[i]
                SettingRow(
                    headline = (n.title?.takeIf { it.isNotBlank() } ?: n.body?.takeIf { it.isNotBlank() } ?: stringResource(R.string.app_detail_recent_no_text)).lineSequence().first(),
                    supporting = listOfNotNull(
                        DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(n.timestamp)),
                        stringResource(n.decision.label()),
                        n.body?.takeIf { n.title != null && it.isNotBlank() }?.lineSequence()?.first(),
                    ).joinToString(" · "),
                )
            }
            item { SectionHeader(stringResource(R.string.app_detail_rules)) }
            items(state.rules.size, key = { "rule:${state.rules[it].id}" }) { i ->
                val rule = state.rules[i]
                SettingRow(
                    headline = rule.pattern,
                    supporting = listOfNotNull(
                        stringResource(when (rule.field) { RuleField.Both -> R.string.rule_field_both; RuleField.Title -> R.string.rule_field_title; RuleField.Body -> R.string.rule_field_body }),
                        if (rule.regex) stringResource(R.string.rule_regex) else null,
                        if (rule.caseSensitive) stringResource(R.string.rule_case_sensitive) else null,
                    ).joinToString(" · "),
                    enabled = state.enabled,
                    trailing = {
                        IconButton(onClick = { onDeleteRule(rule) }) { Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.action_remove)) }
                    },
                )
            }
            item {
                Hint(stringResource(R.string.app_detail_rules_hint))
                TextButton(onClick = { addingRule = true }, Modifier.padding(horizontal = 8.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Text(stringResource(R.string.app_detail_add_rule), Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun RuleDialog(onConfirm: (MuteRule) -> Unit, onDismiss: () -> Unit) {
    var pattern by remember { mutableStateOf("") }
    var field by remember { mutableStateOf(RuleField.Both) }
    var regex by remember { mutableStateOf(false) }
    var caseSensitive by remember { mutableStateOf(false) }
    val regexOk = !regex || runCatching { Regex(pattern) }.isSuccess
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_detail_add_rule)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pattern, onValueChange = { pattern = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(if (regex) R.string.rule_pattern_regex else R.string.rule_pattern_text)) },
                    isError = pattern.isNotEmpty() && !regexOk,
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    RuleField.entries.forEachIndexed { i, f ->
                        SegmentedButton(
                            selected = field == f, onClick = { field = f },
                            shape = SegmentedButtonDefaults.itemShape(i, RuleField.entries.size),
                        ) {
                            Text(stringResource(when (f) { RuleField.Both -> R.string.rule_field_both; RuleField.Title -> R.string.rule_field_title; RuleField.Body -> R.string.rule_field_body }))
                        }
                    }
                }
                SwitchRow(stringResource(R.string.rule_regex), regex, { regex = it })
                SwitchRow(stringResource(R.string.rule_case_sensitive), caseSensitive, { caseSensitive = it })
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(MuteRule(pattern = pattern.trim(), field = field, regex = regex, caseSensitive = caseSensitive)); onDismiss() },
                enabled = pattern.isNotBlank() && regexOk,
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Preview(showBackground = true)
@Composable
private fun AppDetailScreenPreview() = GravelTheme {
    AppDetailScreen(
        state = AppDetailState(
            loading = false, packageName = "com.example.chat", name = "Chat",
            groups = listOf(
                ChannelGroupRow("g1", "Messages", listOf(ChannelRow("c1", "Direct messages", true, 4), ChannelRow("c2", "Groups", false, 0))),
                ChannelGroupRow("g2", null, listOf(ChannelRow("c3", "Promotions", false, 0))),
            ),
        ),
        onBack = {}, onEnabledChange = {}, onChannelEnabledChange = { _, _ -> },
        onAllowDuplicatesChange = {}, onSendImagesChange = {}, onOnlyNotifiedChange = {},
    )
}


private fun AppDetailState.currentMuteChoice(): MuteChoice = when {
    mutedUntil != null -> MuteChoice.OneHour
    mute == AppMute.Always -> MuteChoice.Always
    mute == AppMute.Weekdays -> MuteChoice.Weekdays
    mute == AppMute.Weekends -> MuteChoice.Weekends
    else -> MuteChoice.Off
}

private fun MuteChoice.label(): Int = when (this) {
    MuteChoice.Off -> R.string.mute_off
    MuteChoice.OneHour -> R.string.mute_one_hour
    MuteChoice.UntilTomorrow -> R.string.mute_until_tomorrow
    MuteChoice.Weekdays -> R.string.mute_weekdays
    MuteChoice.Weekends -> R.string.mute_weekends
    MuteChoice.Always -> R.string.mute_always
}

private fun Decision.label(): Int = when (this) {
    Decision.Sent -> R.string.notif_decision_sent
    Decision.LocalOnly -> R.string.notif_decision_local_only
    Decision.GroupSummary -> R.string.notif_decision_group_summary
    Decision.AppMuted -> R.string.notif_decision_app_muted
    Decision.ChannelMuted -> R.string.notif_decision_channel_muted
    Decision.ContactMuted -> R.string.notif_decision_contact_muted
    Decision.Duplicate -> R.string.notif_decision_duplicate
    Decision.ScreenOn -> R.string.notif_decision_screen_on
    Decision.RuleFiltered -> R.string.notif_decision_rule_filtered
    Decision.Empty -> R.string.notif_decision_empty
}

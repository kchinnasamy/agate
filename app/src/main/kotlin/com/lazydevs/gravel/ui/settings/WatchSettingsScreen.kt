package com.lazydevs.gravel.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.R
import com.lazydevs.gravel.settings.ChoiceOption
import com.lazydevs.gravel.settings.PrefRow

@OptIn(ExperimentalMaterial3Api::class)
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
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.watch_settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item { Text(stringResource(R.string.watch_settings_vibration), Modifier.padding(16.dp, 12.dp, 16.dp, 4.dp), style = MaterialTheme.typography.titleMedium) }
            item {
                VibeChoice(stringResource(R.string.watch_settings_vibe_notifications), state.vibes.patterns, state.vibes.notification, onNotificationVibe)
            }
            item {
                VibeChoice(stringResource(R.string.watch_settings_vibe_calendar), state.vibes.patterns, state.vibes.calendar, onCalendarVibe)
            }
            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
            item { Text(stringResource(R.string.watch_settings_watch), Modifier.padding(16.dp, 4.dp, 16.dp, 4.dp), style = MaterialTheme.typography.titleMedium) }
            items(state.prefs.size, key = { state.prefs[it].id }) { i ->
                when (val p = state.prefs[i]) {
                    is PrefRow.Toggle -> LabelledRow(p.name) { Switch(checked = p.value, onCheckedChange = { onToggle(p.id, it) }) }
                    is PrefRow.Choice -> LabelledRow(p.name) {
                        ChoiceMenu(p.options, p.selected) { onChoice(p.id, it) }
                    }
                    is PrefRow.Number -> NumberRow(p, onNumber)
                    is PrefRow.Color -> LabelledRow(p.name) { ColorPicker(p.rgb) { onColor(p.id, it) } }
                }
            }
            if (!state.loading && state.prefs.isEmpty()) {
                item { Text(stringResource(R.string.watch_settings_empty), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

@Composable
private fun LabelledRow(label: String, trailing: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.width(12.dp))
        trailing()
    }
}

@Composable
private fun ChoiceMenu(options: List<ChoiceOption>, selected: Int, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) { Text(options.firstOrNull { it.code == selected }?.label ?: "$selected") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { o ->
                DropdownMenuItem(text = { Text(o.label) }, onClick = { open = false; onSelect(o.code) })
            }
        }
    }
}

@Composable
private fun VibeChoice(label: String, patterns: List<String>, selected: String?, onSelect: (String?) -> Unit) {
    val default = stringResource(R.string.watch_settings_vibe_default)
    var open by remember { mutableStateOf(false) }
    LabelledRow(label) {
        Box {
            TextButton(onClick = { open = true }) { Text(selected ?: default) }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                DropdownMenuItem(text = { Text(default) }, onClick = { open = false; onSelect(null) })
                patterns.forEach { name -> DropdownMenuItem(text = { Text(name) }, onClick = { open = false; onSelect(name) }) }
            }
        }
    }
}

@Composable
private fun NumberRow(p: PrefRow.Number, onNumber: (String, Long) -> Unit) {
    var value by remember(p.id, p.value) { mutableFloatStateOf(p.value.toFloat()) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text("${value.toLong()} ${p.unit}".trim(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(
            value = value,
            onValueChange = { value = it },
            onValueChangeFinished = { onNumber(p.id, value.toLong()) },
            valueRange = p.min.toFloat()..p.max.toFloat(),
        )
    }
}

/** A small fixed palette; the watch LED only renders coarse colours anyway. */
private val PALETTE = listOf(0xFFFFFFu, 0xFFE0B0u, 0xFF0000u, 0xFF8000u, 0xFFFF00u, 0x00FF00u, 0x00FFFFu, 0x0000FFu, 0xFF00FFu)

@Composable
private fun ColorPicker(current: UInt, onPick: (UInt) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PALETTE.forEach { rgb ->
            val selected = rgb == (current and 0xFFFFFFu)
            Box(
                Modifier
                    .size(if (selected) 26.dp else 20.dp)
                    .background(Color(0xFF000000L or rgb.toLong()), CircleShape)
                    .border(if (selected) 2.dp else 1.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                    .clickable { onPick(rgb) },
            )
        }
    }
}

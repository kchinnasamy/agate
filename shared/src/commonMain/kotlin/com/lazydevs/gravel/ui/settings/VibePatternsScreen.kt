package com.lazydevs.gravel.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.res.*
import com.lazydevs.gravel.settings.VibePatternRow
import com.lazydevs.gravel.settings.VibeTimings
import com.lazydevs.gravel.settings.WatchSettingsRepository
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.InsetDivider
import com.lazydevs.gravel.ui.components.ScreenPadding
import com.lazydevs.gravel.ui.components.SectionHeader
import com.lazydevs.gravel.ui.components.SettingRow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class VibePatternsViewModel(private val repository: WatchSettingsRepository) : ViewModel() {
    val patterns: StateFlow<List<VibePatternRow>> = repository.vibes.map { it.details }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Returns false (and saves nothing) when the name is taken or the timings do not parse. */
    fun add(name: String, timingsText: String): Boolean {
        val trimmed = name.trim()
        val timings = VibeTimings.parse(timingsText) ?: return false
        if (trimmed.isEmpty() || patterns.value.any { it.name.equals(trimmed, ignoreCase = true) }) return false
        repository.addVibePattern(trimmed, timings)
        return true
    }

    fun delete(name: String) = repository.deleteVibePattern(name)
}

/** Bundled patterns for reference, custom ones editable; the phone can preview any of them, unless [onPreview] is null. */
@Composable
fun VibePatternsScreen(
    patterns: List<VibePatternRow>,
    onBack: () -> Unit,
    onAdd: (name: String, timings: String) -> Boolean,
    onDelete: (String) -> Unit,
    onPreview: ((List<Long>) -> Unit)?,
) {
    var adding by remember { mutableStateOf(false) }
    if (adding) PatternDialog(onAdd = onAdd, onPreview = onPreview, onDismiss = { adding = false })
    Scaffold(
        topBar = {
            GravelTopBar(stringResource(Res.string.vibe_patterns_title), onBack) {
                IconButton(onClick = { adding = true }) { Icon(Icons.Outlined.Add, contentDescription = stringResource(Res.string.vibe_patterns_add)) }
            }
        },
    ) { padding ->
        val (custom, bundled) = patterns.partition { !it.bundled }
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = ScreenPadding) {
            item { Hint(stringResource(Res.string.vibe_patterns_hint), Modifier.padding(bottom = 8.dp, start = 0.dp, end = 0.dp)) }
            item { SectionHeader(stringResource(Res.string.vibe_patterns_custom), Modifier.padding(start = 0.dp)) }
            item {
                if (custom.isEmpty()) {
                    Hint(stringResource(Res.string.vibe_patterns_none), Modifier.padding(horizontal = 0.dp))
                } else {
                    PatternCard(custom, onPreview, onDelete)
                }
            }
            item { SectionHeader(stringResource(Res.string.vibe_patterns_bundled), Modifier.padding(start = 0.dp)) }
            item { PatternCard(bundled, onPreview, onDelete = null) }
        }
    }
}

@Composable
private fun PatternCard(rows: List<VibePatternRow>, onPreview: ((List<Long>) -> Unit)?, onDelete: ((String) -> Unit)?) {
    Card(Modifier.fillMaxWidth()) {
        Column {
            rows.forEachIndexed { index, row ->
                if (index > 0) InsetDivider()
                SettingRow(
                    headline = row.name,
                    supporting = VibeTimings.format(row.timings) + " ms",
                    trailing = {
                        Row {
                            if (onPreview != null) {
                                IconButton(onClick = { onPreview(row.timings) }) { Icon(Icons.Outlined.PlayArrow, contentDescription = stringResource(Res.string.vibe_patterns_preview)) }
                            }
                            if (onDelete != null) {
                                IconButton(onClick = { onDelete(row.name) }) { Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.action_remove)) }
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun PatternDialog(onAdd: (String, String) -> Boolean, onPreview: ((List<Long>) -> Unit)?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var timings by remember { mutableStateOf("200, 75, 200") }
    var rejected by remember { mutableStateOf(false) }
    val parsed = VibeTimings.parse(timings)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.vibe_patterns_add)) },
        text = {
            Column {
                OutlinedTextField(
                    value = name, onValueChange = { name = it; rejected = false }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(Res.string.vibe_patterns_name)) }, isError = rejected,
                )
                OutlinedTextField(
                    value = timings, onValueChange = { timings = it }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    label = { Text(stringResource(Res.string.vibe_patterns_timings)) }, isError = timings.isNotBlank() && parsed == null,
                    supportingText = { Text(stringResource(Res.string.vibe_patterns_timings_hint)) },
                )
                if (onPreview != null) {
                    TextButton(onClick = { parsed?.let(onPreview) }, enabled = parsed != null) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                        Text(stringResource(Res.string.vibe_patterns_preview), Modifier.padding(start = 4.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (onAdd(name, timings)) onDismiss() else rejected = true }, enabled = parsed != null && name.isNotBlank()) {
                Text(stringResource(Res.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

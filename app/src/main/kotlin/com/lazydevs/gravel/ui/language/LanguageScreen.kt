package com.lazydevs.gravel.ui.language

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.R
import com.lazydevs.gravel.language.LanguageInstall
import com.lazydevs.gravel.language.LanguagePackRow
import com.lazydevs.gravel.language.LanguageRepository
import com.lazydevs.gravel.language.LanguageState
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.InsetDivider
import com.lazydevs.gravel.ui.components.SectionHeader
import com.lazydevs.gravel.ui.components.SettingRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class LanguageUiState(
    val state: LanguageState = LanguageState(),
    val packs: List<LanguagePackRow> = emptyList(),
    val loading: Boolean = true,
    val message: String? = null,
)

class LanguageViewModel(private val repository: LanguageRepository) : ViewModel() {
    private val packs = MutableStateFlow<List<LanguagePackRow>>(emptyList())
    private val loading = MutableStateFlow(true)
    private val message = MutableStateFlow<String?>(null)

    val state: StateFlow<LanguageUiState> = combine(repository.state, packs, loading, message) { s, p, l, m ->
        LanguageUiState(s, p, l, m)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LanguageUiState())

    private var lastConnected: Boolean? = null
    private var lastInstall: LanguageInstall? = null

    /** Re-reads the watch's slots whenever the connection or an install finishes. */
    fun observe() {
        viewModelScope.launch {
            repository.state.collect { s ->
                val changed = s.connected != lastConnected || (lastInstall is LanguageInstall.Installing && s.install !is LanguageInstall.Installing)
                lastConnected = s.connected; lastInstall = s.install
                if (changed) refresh()
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            packs.value = runCatching { repository.packs() }.getOrDefault(emptyList())
            loading.value = false
        }
    }

    fun activate(slot: Int?, failed: String) {
        viewModelScope.launch { if (!repository.activate(slot)) message.value = failed; refresh() }
    }

    fun remove(slot: Int, failed: String) {
        viewModelScope.launch { if (!repository.remove(slot)) message.value = failed; refresh() }
    }

    fun install(file: File?, unreadable: String, notPbl: String) {
        when {
            file == null -> message.value = unreadable
            !file.name.endsWith(".pbl", ignoreCase = true) -> message.value = notPbl
            else -> viewModelScope.launch { repository.install(kotlinx.io.files.Path(file.absolutePath)) }
        }
    }

    fun messageShown() { message.value = null }
}

@Composable
fun LanguageScreen(
    ui: LanguageUiState,
    onBack: () -> Unit,
    onActivate: (Int?) -> Unit,
    onRemove: (Int) -> Unit,
    onPickFile: () -> Unit,
) {
    Scaffold(topBar = { GravelTopBar(stringResource(R.string.language_title), onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (!ui.state.connected) {
                Hint(stringResource(R.string.firmware_no_watch), Modifier.padding(horizontal = 0.dp))
                return@Column
            }
            ui.message?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp)) }
            (ui.state.install as? LanguageInstall.Installing)?.let { inst ->
                Text(stringResource(R.string.language_installing, inst.name), style = MaterialTheme.typography.bodyMedium)
                LinearProgressIndicator(progress = { inst.progress }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
            }
            (ui.state.install as? LanguageInstall.Failed)?.let { Text(stringResource(R.string.language_failed, it.error), color = MaterialTheme.colorScheme.error) }
            SectionHeader(stringResource(R.string.language_on_watch), Modifier.padding(start = 0.dp))
            Card(Modifier.fillMaxWidth()) {
                Column {
                    SettingRow(
                        headline = stringResource(R.string.language_english),
                        supporting = stringResource(R.string.language_built_in),
                        leading = { RadioButton(selected = ui.packs.none { it.active }, onClick = null) },
                        onClick = { onActivate(null) },
                    )
                    ui.packs.forEach { pack ->
                        InsetDivider()
                        SettingRow(
                            headline = pack.name.ifBlank { pack.locale },
                            supporting = stringResource(R.string.language_pack_detail, pack.locale, pack.version),
                            leading = { RadioButton(selected = pack.active, onClick = null) },
                            onClick = { onActivate(pack.slot) },
                            trailing = {
                                IconButton(onClick = { onRemove(pack.slot) }) { Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.action_remove)) }
                            },
                        )
                    }
                }
            }
            Hint(stringResource(R.string.language_hint), Modifier.padding(vertical = 12.dp))
            Button(onClick = onPickFile, enabled = ui.state.install !is LanguageInstall.Installing) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                Text(stringResource(R.string.language_choose_file), Modifier.padding(start = 8.dp))
            }
        }
    }
}

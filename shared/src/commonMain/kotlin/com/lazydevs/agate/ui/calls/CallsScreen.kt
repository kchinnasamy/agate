package com.lazydevs.agate.ui.calls

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material3.Card
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Download
import com.lazydevs.agate.ui.apps.RestoreState
import com.lazydevs.agate.ui.components.SectionHeader
import com.lazydevs.agate.ui.components.SettingRow
import com.lazydevs.agate.res.*
import com.lazydevs.agate.settings.PhonePrefs
import com.lazydevs.agate.settings.PhoneSettings
import com.lazydevs.agate.ui.components.AgateTopBar
import com.lazydevs.agate.ui.components.Hint
import com.lazydevs.agate.ui.components.InsetDivider
import com.lazydevs.agate.ui.components.NavRow
import com.lazydevs.agate.ui.components.SwitchRow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Shared by the Calls screen and the app options screen; both edit [PhonePrefs]. */
class PhoneSettingsViewModel(private val settings: PhoneSettings) : ViewModel() {
    val prefs: StateFlow<PhonePrefs> = settings.prefs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PhonePrefs())
    fun edit(change: (PhonePrefs) -> PhonePrefs) = settings.update(change)
}

@Composable
fun CallsScreen(prefs: PhonePrefs, onBack: () -> Unit, onEdit: ((PhonePrefs) -> PhonePrefs) -> Unit, onOpenContacts: (() -> Unit)?) {
    Scaffold(topBar = { AgateTopBar(stringResource(Res.string.calls_title), onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Card(Modifier.fillMaxWidth()) {
                Column {
                    SwitchRow(
                        headline = stringResource(Res.string.calls_mute_ringer),
                        supporting = stringResource(Res.string.calls_mute_ringer_hint),
                        checked = prefs.muteCallSoundsWhenConnected,
                        onCheckedChange = { on -> onEdit { it.copy(muteCallSoundsWhenConnected = on) } },
                    )
                    SwitchRow(
                        headline = stringResource(Res.string.calls_speaker),
                        supporting = stringResource(Res.string.calls_speaker_hint),
                        checked = prefs.answerOnSpeaker,
                        onCheckedChange = { on -> onEdit { it.copy(answerOnSpeaker = on) } },
                    )
                    if (onOpenContacts != null) {
                        InsetDivider()
                        NavRow(stringResource(Res.string.contacts_title), onOpenContacts, icon = Icons.Outlined.Contacts, supporting = stringResource(Res.string.contacts_summary))
                    }
                }
            }
            Hint(stringResource(Res.string.calls_hint), Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
fun AppOptionsScreen(
    prefs: PhonePrefs,
    onBack: () -> Unit,
    onEdit: ((PhonePrefs) -> PhonePrefs) -> Unit,
    restore: RestoreState = RestoreState(),
    onExport: () -> Unit = {},
    onRestore: () -> Unit = {},
) {
    Scaffold(topBar = { AgateTopBar(stringResource(Res.string.app_options_title), onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            SectionHeader(stringResource(Res.string.backup_title), Modifier.padding(start = 0.dp))
            Card(Modifier.fillMaxWidth()) {
                Column {
                    SettingRow(stringResource(Res.string.backup_export), supporting = stringResource(Res.string.backup_export_hint), icon = Icons.Outlined.Upload, onClick = onExport)
                    InsetDivider()
                    SettingRow(
                        stringResource(Res.string.backup_restore),
                        supporting = when {
                            restore.invalid -> stringResource(Res.string.backup_invalid)
                            restore.running -> stringResource(Res.string.backup_restoring, restore.installed + restore.skipped + restore.missing, restore.total)
                            restore.finished -> stringResource(Res.string.backup_restored, restore.installed, restore.skipped, restore.missing)
                            else -> stringResource(Res.string.backup_restore_hint)
                        },
                        icon = Icons.Outlined.Download,
                        enabled = !restore.running,
                        onClick = onRestore,
                    )
                }
            }
            SectionHeader(stringResource(Res.string.app_options_behaviour), Modifier.padding(start = 0.dp))
            Card(Modifier.fillMaxWidth()) {
                Column {
                    SwitchRow(
                        headline = stringResource(Res.string.app_options_faces_recent),
                        supporting = stringResource(Res.string.app_options_faces_recent_hint),
                        checked = prefs.facesByLastUsed,
                        onCheckedChange = { on -> onEdit { it.copy(facesByLastUsed = on) } },
                    )
                    InsetDivider()
                    SwitchRow(
                        headline = stringResource(Res.string.app_options_music_seek),
                        supporting = stringResource(Res.string.app_options_music_seek_hint),
                        checked = prefs.musicSeek,
                        onCheckedChange = { on -> onEdit { it.copy(musicSeek = on) } },
                    )
                    SwitchRow(
                        headline = stringResource(Res.string.app_options_music_paused),
                        supporting = stringResource(Res.string.app_options_music_paused_hint),
                        checked = prefs.musicAlwaysPaused,
                        onCheckedChange = { on -> onEdit { it.copy(musicAlwaysPaused = on) } },
                    )
                }
            }
            SectionHeader(stringResource(Res.string.app_options_updates), Modifier.padding(start = 0.dp))
            Card(Modifier.fillMaxWidth()) {
                Column {
                    SwitchRow(
                        headline = stringResource(Res.string.app_options_preload),
                        supporting = stringResource(Res.string.app_options_preload_hint),
                        checked = prefs.preloadAppUpdates,
                        onCheckedChange = { on -> onEdit { it.copy(preloadAppUpdates = on) } },
                    )
                    SwitchRow(
                        headline = stringResource(Res.string.app_options_wifi_only),
                        supporting = stringResource(Res.string.app_options_wifi_only_hint),
                        checked = prefs.appUpdatesWifiOnly,
                        enabled = prefs.preloadAppUpdates,
                        onCheckedChange = { on -> onEdit { it.copy(appUpdatesWifiOnly = on) } },
                    )
                }
            }
        }
    }
}

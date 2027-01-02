package com.lazydevs.agate.ui.voice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import com.lazydevs.agate.ui.activity.bytesLabel
import com.lazydevs.agate.voice.whisper.WhisperModels
import com.lazydevs.agate.voice.whisper.WhisperModel
import com.lazydevs.agate.voice.whisper.ModelState
import androidx.compose.material3.LinearProgressIndicator
import kotlinx.coroutines.launch
import com.lazydevs.agate.voice.rebble.RebbleVoice
import com.lazydevs.agate.voice.SpeechRecognizers
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lazydevs.agate.res.*
import com.lazydevs.agate.ui.components.AgateTopBar
import com.lazydevs.agate.ui.components.Hint
import com.lazydevs.agate.ui.components.InsetDivider
import com.lazydevs.agate.ui.components.ScreenPadding
import com.lazydevs.agate.ui.components.SectionHeader
import com.lazydevs.agate.ui.components.SettingRow
import com.lazydevs.agate.voice.RecognizerOption
import org.jetbrains.compose.resources.stringResource

/**
 * Which recognizer turns watch dictation into text: the phone's default, or any speech recognizer
 * installed on the phone, picked by name (no need to make it the phone's default).
 */
@Composable
fun DictationScreen(
    defaultName: String?,
    installed: List<RecognizerOption>,
    chosen: String?,
    onChoose: (id: String?) -> Unit,
    onBack: () -> Unit,
    rebble: RebbleVoice.State = RebbleVoice.State.SignedOut,
    onRebbleSignIn: () -> Unit = {},
    /** Signs in with a pasted link; returns a message for the user. */
    onRebblePaste: suspend (String) -> String = { "" },
    onRebbleSignOut: () -> Unit = {},
    /** Null where Agate's own Whisper isn't built in. */
    models: Map<String, ModelState>? = null,
    onDownloadModel: (String) -> Unit = {},
    onCancelModel: (String) -> Unit = {},
    onDeleteModel: (String) -> Unit = {},
    onImportModel: () -> Unit = {},
    importedBytes: Long? = null,
) {
    val readyModels = WhisperModels.CATALOG.map { it.id }.plus(WhisperModels.IMPORTED).filter { models?.get(it) == ModelState.Ready }
    val rebbleUsable = rebble == RebbleVoice.State.SignedIn(hasVoice = true)
    Scaffold(topBar = { AgateTopBar(stringResource(Res.string.dictation_title), onBack) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { SectionHeader(stringResource(Res.string.dictation_recognizer)) }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column {
                        Choice(
                            headline = stringResource(Res.string.dictation_phone_default),
                            supporting = defaultName?.let { stringResource(Res.string.dictation_phone_default_is, it) }
                                ?: stringResource(Res.string.dictation_phone_default_none),
                            selected = chosen == null || (
                                installed.none { it.id == chosen } &&
                                    !(chosen == SpeechRecognizers.REBBLE && rebbleUsable) &&
                                    readyModels.none { WhisperModels.choiceId(it) == chosen }
                                ),
                            onClick = { onChoose(null) },
                        )
                        installed.forEach { option ->
                            InsetDivider()
                            Choice(option.name, supporting = null, selected = chosen == option.id, onClick = { onChoose(option.id) })
                        }
                        readyModels.forEach { id ->
                            InsetDivider()
                            Choice(
                                stringResource(Res.string.dictation_whisper_choice, modelName(id)),
                                supporting = stringResource(Res.string.dictation_whisper_choice_hint),
                                selected = chosen == WhisperModels.choiceId(id),
                                onClick = { onChoose(WhisperModels.choiceId(id)) },
                            )
                        }
                        if (rebbleUsable) {
                            InsetDivider()
                            Choice(
                                stringResource(Res.string.dictation_rebble),
                                supporting = stringResource(Res.string.dictation_rebble_choice_hint),
                                selected = chosen == SpeechRecognizers.REBBLE,
                                onClick = { onChoose(SpeechRecognizers.REBBLE) },
                            )
                        }
                    }
                }
            }
            item { Hint(stringResource(Res.string.dictation_recognizer_hint), Modifier.padding(horizontal = 0.dp)) }
            if (models != null) {
                item { SectionHeader(stringResource(Res.string.dictation_whisper)) }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column {
                            WhisperModels.CATALOG.forEachIndexed { index, model ->
                                if (index > 0) InsetDivider()
                                ModelRow(model, models[model.id] ?: ModelState.Missing, onDownloadModel, onCancelModel, onDeleteModel)
                            }
                            InsetDivider()
                            if (models[WhisperModels.IMPORTED] == ModelState.Ready) {
                                SettingRow(
                                    headline = modelName(WhisperModels.IMPORTED),
                                    supporting = importedBytes?.let { stringResource(Res.string.dictation_whisper_ready, bytesLabel(it)) },
                                    trailing = { TextButton(onClick = { onDeleteModel(WhisperModels.IMPORTED) }) { Text(stringResource(Res.string.action_remove)) } },
                                )
                            } else {
                                SettingRow(
                                    headline = stringResource(Res.string.dictation_whisper_import),
                                    supporting = stringResource(Res.string.dictation_whisper_import_hint),
                                    onClick = onImportModel,
                                )
                            }
                        }
                    }
                }
                val hasWristotle = installed.any { it.id.startsWith("com.lazydevs.wristotle") }
                item {
                    Hint(
                        stringResource(if (hasWristotle) Res.string.dictation_whisper_hint_wristotle else Res.string.dictation_whisper_hint),
                        Modifier.padding(horizontal = 0.dp),
                    )
                }
            }
            item { SectionHeader(stringResource(Res.string.dictation_rebble)) }
            item { RebbleCard(rebble, onRebbleSignIn, onRebblePaste, onRebbleSignOut) }
        }
    }
}

@Composable
private fun ModelRow(
    model: WhisperModel,
    state: ModelState,
    onDownload: (String) -> Unit,
    onCancel: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val size = bytesLabel(model.bytes)
    SettingRow(
        headline = modelName(model.id),
        supporting = when (state) {
            ModelState.Missing -> if (model.slow) stringResource(Res.string.dictation_whisper_slow, size) else size
            is ModelState.Downloading -> stringResource(Res.string.dictation_whisper_downloading, state.progress?.let { "${(it * 100).toInt()}%" } ?: "…")
            ModelState.Ready -> stringResource(Res.string.dictation_whisper_ready, size)
            is ModelState.Failed -> state.reason
        },
        trailing = {
            when (state) {
                ModelState.Missing, is ModelState.Failed -> TextButton(onClick = { onDownload(model.id) }) { Text(stringResource(Res.string.dictation_whisper_download)) }
                is ModelState.Downloading -> TextButton(onClick = { onCancel(model.id) }) { Text(stringResource(Res.string.action_cancel)) }
                ModelState.Ready -> TextButton(onClick = { onDelete(model.id) }) { Text(stringResource(Res.string.action_remove)) }
            }
        },
    )
    if (state is ModelState.Downloading) {
        val progress = state.progress
        if (progress != null) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        else LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
    }
}

@Composable
private fun modelName(id: String): String = stringResource(
    when (id) {
        "tiny.en" -> Res.string.dictation_whisper_tiny_en
        "base.en" -> Res.string.dictation_whisper_base_en
        "small.en" -> Res.string.dictation_whisper_small_en
        "small" -> Res.string.dictation_whisper_small
        WhisperModels.IMPORTED -> Res.string.dictation_whisper_imported
        else -> Res.string.dictation_whisper_base
    },
)

/** Rebble's subscription dictation: off until the user signs in here and then picks it above. */
@Composable
private fun RebbleCard(state: RebbleVoice.State, onSignIn: () -> Unit, onPaste: suspend (String) -> String, onSignOut: () -> Unit) {
    var link by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (state) {
                RebbleVoice.State.SignedOut -> {
                    Text(stringResource(Res.string.dictation_rebble_intro), style = MaterialTheme.typography.bodyMedium)
                    FilledTonalButton(onClick = onSignIn) { Text(stringResource(Res.string.dictation_rebble_sign_in)) }
                    OutlinedTextField(
                        value = link,
                        onValueChange = { link = it },
                        singleLine = true,
                        label = { Text(stringResource(Res.string.dictation_rebble_paste)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(onClick = { scope.launch { message = onPaste(link); link = "" } }, enabled = link.isNotBlank()) {
                        Text(stringResource(Res.string.dictation_rebble_use_link))
                    }
                }
                is RebbleVoice.State.SignedIn -> {
                    Text(
                        stringResource(if (state.hasVoice) Res.string.dictation_rebble_signed_in else Res.string.dictation_rebble_no_voice),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = { message = null; onSignOut() }) { Text(stringResource(Res.string.dictation_rebble_sign_out)) }
                }
            }
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun Choice(headline: String, supporting: String?, selected: Boolean, onClick: () -> Unit) {
    SettingRow(
        headline = headline,
        supporting = supporting,
        leading = { RadioButton(selected = selected, onClick = onClick) },
        onClick = onClick,
    )
}

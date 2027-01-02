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
) {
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
                            selected = chosen == null || installed.none { it.id == chosen },
                            onClick = { onChoose(null) },
                        )
                        installed.forEach { option ->
                            InsetDivider()
                            Choice(option.name, supporting = null, selected = chosen == option.id, onClick = { onChoose(option.id) })
                        }
                    }
                }
            }
            item { Hint(stringResource(Res.string.dictation_recognizer_hint), Modifier.padding(horizontal = 0.dp)) }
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

package com.lazydevs.gravel.ui.notificationapps

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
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
import com.lazydevs.gravel.notifications.NotificationSettings
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.InsetDivider
import com.lazydevs.gravel.ui.components.ScreenPadding
import com.lazydevs.gravel.ui.components.SettingRow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class QuickRepliesViewModel(private val settings: NotificationSettings) : ViewModel() {
    val replies: StateFlow<List<String>> = settings.prefs.map { it.quickReplies }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(text: String) = save(replies.value + text)

    fun replace(index: Int, text: String) = save(replies.value.toMutableList().also { if (index in it.indices) it[index] = text })

    fun remove(index: Int) = save(replies.value.filterIndexed { i, _ -> i != index })

    private fun save(list: List<String>) {
        val cleaned = list.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned != replies.value) settings.setQuickReplies(cleaned)
    }
}

/** The canned answers the watch offers when replying; edit, add or remove them. */
@Composable
fun QuickRepliesScreen(
    replies: List<String>,
    onBack: () -> Unit,
    onAdd: (String) -> Unit,
    onReplace: (Int, String) -> Unit,
    onRemove: (Int) -> Unit,
) {
    var editing by remember { mutableStateOf<Int?>(null) } // -1 = new
    editing?.let { index ->
        ReplyDialog(
            initial = replies.getOrNull(index).orEmpty(),
            onConfirm = { text -> if (index < 0) onAdd(text) else onReplace(index, text) },
            onDismiss = { editing = null },
        )
    }
    Scaffold(
        topBar = {
            GravelTopBar(stringResource(Res.string.quick_replies_title), onBack) {
                IconButton(onClick = { editing = -1 }) { Icon(Icons.Outlined.Add, contentDescription = stringResource(Res.string.quick_replies_add)) }
            }
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = ScreenPadding) {
            item { Hint(stringResource(Res.string.quick_replies_hint), Modifier.padding(bottom = 12.dp, start = 0.dp, end = 0.dp)) }
            if (replies.isEmpty()) {
                item { Hint(stringResource(Res.string.quick_replies_empty), Modifier.padding(horizontal = 0.dp)) }
            } else {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column {
                            replies.forEachIndexed { index, reply ->
                                if (index > 0) InsetDivider()
                                SettingRow(
                                    headline = reply,
                                    onClick = { editing = index },
                                    trailing = {
                                        IconButton(onClick = { onRemove(index) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.action_remove))
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplyDialog(initial: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial.isEmpty()) Res.string.quick_replies_add else Res.string.quick_replies_edit)) },
        text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.trim()); onDismiss() }, enabled = text.isNotBlank()) { Text(stringResource(Res.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

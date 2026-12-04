package com.lazydevs.gravel.ui.contacts

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.res.*
import com.lazydevs.gravel.contacts.ContactMute
import com.lazydevs.gravel.contacts.ContactRow
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.LetterTile
import com.lazydevs.gravel.ui.components.SectionHeader
import com.lazydevs.gravel.ui.components.SettingRow

@Composable
fun ContactsScreen(
    state: ContactsState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onOnlyNotifiedChange: (Boolean) -> Unit,
    onUpdate: (id: String, mute: ContactMute, vibePattern: String?) -> Unit,
) {
    var editing by remember { mutableStateOf<ContactRow?>(null) }
    editing?.let { contact ->
        // Follow the list so the dialog reflects the choice as soon as it is applied.
        val current = state.contacts.firstOrNull { it.id == contact.id } ?: contact
        ContactDialog(current, state.vibePatterns, onUpdate, onDismiss = { editing = null })
    }
    Scaffold(topBar = { GravelTopBar(stringResource(Res.string.contacts_title), onBack) }) { padding ->
        if (!state.granted) {
            Column(Modifier.fillMaxSize().padding(padding)) { Hint(stringResource(Res.string.contacts_no_permission)) }
            return@Scaffold
        }
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            item { Hint(stringResource(Res.string.contacts_hint)) }
            item {
                OutlinedTextField(
                    value = state.query, onValueChange = onQueryChange, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text(stringResource(Res.string.contacts_search)) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                )
            }
            item {
                Row(Modifier.padding(horizontal = 16.dp)) {
                    FilterChip(selected = state.onlyNotified, onClick = { onOnlyNotifiedChange(!state.onlyNotified) }, label = { Text(stringResource(Res.string.contacts_only_notified)) })
                }
            }
            if (state.loading && state.contacts.isEmpty()) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(16.dp)) }
            } else if (state.contacts.isEmpty()) {
                item { Hint(stringResource(Res.string.contacts_empty)) }
            }
            items(state.contacts, key = { it.id }) { contact ->
                SettingRow(
                    headline = contact.name,
                    supporting = listOfNotNull(
                        if (contact.notificationCount > 0) pluralStringResource(Res.plurals.notification_apps_recent_count, contact.notificationCount, contact.notificationCount) else null,
                        when (contact.mute) {
                            ContactMute.Muted -> stringResource(Res.string.contacts_muted)
                            ContactMute.Priority -> stringResource(Res.string.contacts_priority)
                            ContactMute.Normal -> null
                        },
                        contact.vibePattern,
                    ).joinToString(" · ").ifEmpty { null },
                    leading = { LetterTile(contact.name) },
                    onClick = { editing = contact },
                )
            }
        }
    }
}

@Composable
private fun ContactDialog(contact: ContactRow, patterns: List<String>, onUpdate: (String, ContactMute, String?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(contact.name) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                SectionHeader(stringResource(Res.string.contacts_notifications), Modifier.padding(start = 0.dp))
                ContactMute.entries.forEach { mute ->
                    RadioRow(
                        label = stringResource(when (mute) { ContactMute.Normal -> Res.string.contacts_normal; ContactMute.Muted -> Res.string.contacts_muted; ContactMute.Priority -> Res.string.contacts_priority }),
                        supporting = when (mute) { ContactMute.Priority -> stringResource(Res.string.contacts_priority_hint); else -> null },
                        selected = contact.mute == mute,
                        onClick = { onUpdate(contact.id, mute, contact.vibePattern) },
                    )
                }
                if (patterns.isNotEmpty()) {
                    SectionHeader(stringResource(Res.string.contacts_vibration), Modifier.padding(start = 0.dp))
                    RadioRow(stringResource(Res.string.watch_settings_vibe_default), null, contact.vibePattern == null) { onUpdate(contact.id, contact.mute, null) }
                    patterns.forEach { p -> RadioRow(p, null, contact.vibePattern == p) { onUpdate(contact.id, contact.mute, p) } }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_done)) } },
    )
}

@Composable
private fun RadioRow(label: String, supporting: String?, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        headlineContent = { Text(label) },
        supportingContent = supporting?.let { { Text(it, style = MaterialTheme.typography.bodySmall) } },
        leadingContent = { RadioButton(selected = selected, onClick = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

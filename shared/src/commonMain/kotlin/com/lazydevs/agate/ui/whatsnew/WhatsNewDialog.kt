package com.lazydevs.agate.ui.whatsnew

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lazydevs.agate.res.*
import com.lazydevs.agate.whatsnew.ReleaseNote
import org.jetbrains.compose.resources.stringResource

/** Release notes, newest first: each version's heading, its platforms, then one bullet per change. */
@Composable
fun WhatsNewDialog(notes: List<ReleaseNote>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.whats_new_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                notes.forEachIndexed { index, note ->
                    if (index > 0) HorizontalDivider()
                    Version(note)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_done)) } },
    )
}

@Composable
private fun Version(note: ReleaseNote) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Column {
            Text(stringResource(Res.string.whats_new_version, note.versionName), style = MaterialTheme.typography.titleMedium)
            note.platforms?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        note.points.forEach { point ->
            // A hanging indent: wrapped lines line up with the text, not the bullet.
            Row {
                Text("•", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(16.dp))
                Text(point, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 4.dp))
            }
        }
    }
}

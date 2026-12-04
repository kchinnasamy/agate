package com.lazydevs.gravel.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.res.*

/** Free ways to help first, money last and explicitly optional. Same links as the README. */
@Composable
fun SupportCard() {
    val uriHandler = LocalUriHandler.current
    val open: (String) -> Unit = { url -> runCatching { uriHandler.openUri(url) } }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(Res.string.support_description), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(Res.string.support_free), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
            TextButton(onClick = { open(URL_REPO) }) { Text(stringResource(Res.string.support_star)) }
            TextButton(onClick = { open(URL_ISSUES) }) { Text(stringResource(Res.string.support_report)) }
            Text(stringResource(Res.string.support_paid), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
            Text(
                stringResource(Res.string.support_caveat),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = { open(URL_BMC) }, Modifier.fillMaxWidth().padding(top = 4.dp)) { Text(stringResource(Res.string.support_coffee)) }
            Button(onClick = { open(URL_LIBERAPAY) }, Modifier.fillMaxWidth()) { Text(stringResource(Res.string.support_liberapay)) }
        }
    }
}

private const val URL_REPO = "https://github.com/kchinnasamy/gravel"
private const val URL_ISSUES = "https://github.com/kchinnasamy/gravel/issues"
private const val URL_BMC = "https://buymeacoffee.com/lazydevs"
private const val URL_LIBERAPAY = "https://liberapay.com/lazydevs/donate"

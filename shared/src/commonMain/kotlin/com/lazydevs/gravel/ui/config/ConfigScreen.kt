package com.lazydevs.gravel.ui.config

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.lazydevs.gravel.res.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen(
    title: String,
    state: ConfigState,
    onBack: () -> Unit,
    onPageClosed: (data: String) -> Unit,
) {
    LaunchedEffect(state) { if (state is ConfigState.Done) onBack() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            when (state) {
                ConfigState.Loading -> CircularProgressIndicator()
                is ConfigState.Unavailable -> Text(
                    stringResource(Res.string.config_unavailable, state.reason),
                    Modifier.padding(24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                is ConfigState.Page -> ConfigWebView(state.url, onPageClosed)
                ConfigState.Done -> Unit
            }
        }
    }
}

/** The page itself; it reports `pebblejs://close#<data>` through [onPageClosed]. */
@Composable
internal expect fun ConfigWebView(url: String, onPageClosed: (String) -> Unit)

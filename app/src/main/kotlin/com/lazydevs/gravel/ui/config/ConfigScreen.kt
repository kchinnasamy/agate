package com.lazydevs.gravel.ui.config

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.lazydevs.gravel.R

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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            when (state) {
                ConfigState.Loading -> CircularProgressIndicator()
                is ConfigState.Unavailable -> Text(
                    stringResource(R.string.config_unavailable, state.reason),
                    Modifier.padding(24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                is ConfigState.Page -> ConfigWebView(state.url, onPageClosed)
                ConfigState.Done -> Unit
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ConfigWebView(url: String, onPageClosed: (String) -> Unit) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true // config pages are web apps
                settings.domStorageEnabled = true
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val target = request.url
                        if (target.scheme == "pebblejs" && target.host == "close") {
                            // Convention from the Pebble SDK: the page returns its settings in the fragment.
                            onPageClosed(target.encodedFragment.orEmpty())
                            return true
                        }
                        return false
                    }
                }
                loadUrl(url)
            }
        },
        onRelease = { it.destroy() },
    )
}

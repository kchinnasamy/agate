package com.lazydevs.gravel.ui.config

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal actual fun ConfigWebView(url: String, onPageClosed: (String) -> Unit) {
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

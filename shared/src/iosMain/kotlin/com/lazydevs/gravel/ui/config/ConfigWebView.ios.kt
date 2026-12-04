package com.lazydevs.gravel.ui.config

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject

/** Catches the Pebble SDK's close URL; the page returns its settings in the fragment. */
private class CloseCatcher(private val onPageClosed: (String) -> Unit) : NSObject(), WKNavigationDelegateProtocol {
    override fun webView(
        webView: WKWebView,
        decidePolicyForNavigationAction: WKNavigationAction,
        decisionHandler: (WKNavigationActionPolicy) -> Unit,
    ) {
        val target = decidePolicyForNavigationAction.request.URL
        if (target?.scheme == "pebblejs" && target.host == "close") {
            onPageClosed(target.fragment.orEmpty())
            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
        } else {
            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun ConfigWebView(url: String, onPageClosed: (String) -> Unit) {
    // WKWebView holds its delegate weakly, so the composition keeps it alive.
    val delegate = remember { CloseCatcher(onPageClosed) }
    UIKitView(
        factory = {
            WKWebView(frame = kotlinx.cinterop.cValue { }, configuration = WKWebViewConfiguration()).apply {
                navigationDelegate = delegate
                NSURL.URLWithString(url)?.let { loadRequest(NSURLRequest.requestWithURL(it)) }
            }
        },
        modifier = Modifier.fillMaxSize(),
    )
}

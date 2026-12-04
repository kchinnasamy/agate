package com.lazydevs.gravel.ios

import androidx.compose.ui.window.ComposeUIViewController
import com.lazydevs.gravel.ui.GravelApp
import com.lazydevs.gravel.ui.theme.GravelTheme
import platform.UIKit.UIViewController

private val graph by lazy { IosGraph().also { it.start() } }
private val platform by lazy { IosPlatform(graph) }

/** The whole Gravel UI, for the Swift app to show. */
fun MainViewController(): UIViewController = ComposeUIViewController {
    GravelTheme { GravelApp(graph, platform) }
}

package com.lazydevs.agate.ios

import androidx.compose.ui.window.ComposeUIViewController
import com.lazydevs.agate.ui.AgateApp
import com.lazydevs.agate.ui.theme.AgateTheme
import platform.UIKit.UIViewController

private val graph by lazy { IosGraph().also { it.start() } }
private val platform by lazy { IosPlatform(graph) }

/**
 * Starts the watch connection. The Swift app calls this at launch, not when the UI appears: when
 * iOS relaunches Agate in the background to restore the Bluetooth connection, no window is shown,
 * and the connection must still come back.
 */
fun startAgate() {
    graph
}

/** The whole Agate UI, for the Swift app to show. */
fun MainViewController(): UIViewController = ComposeUIViewController {
    AgateTheme { AgateApp(graph, platform) }
}

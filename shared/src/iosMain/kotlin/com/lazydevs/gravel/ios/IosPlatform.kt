package com.lazydevs.gravel.ios

import androidx.compose.runtime.Composable
import com.lazydevs.gravel.companion.SystemDialog
import com.lazydevs.gravel.core.Screenshot
import com.lazydevs.gravel.ui.GravelPlatform
import kotlinx.io.files.Path
import platform.Foundation.NSBundle
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString

/**
 * The iOS side of [GravelPlatform]. iOS asks for permissions when a feature is first used, so
 * a permission request asks for it then (or opens Settings once refused). File pickers and exports come later.
 */
class IosPlatform internal constructor(private val graph: IosGraph) : GravelPlatform {
    override val version: String =
        NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""

    @Composable
    override fun rememberPermissionRequest(anyGrantSuffices: Boolean, onResult: () -> Unit): (List<String>) -> Unit = { permissions ->
        when {
            IosPermissions.CALENDAR in permissions -> (graph.calendarAccess as IosCalendarAccess).request(onResult)
            IosPermissions.LOCATION in permissions -> graph.location.request(onResult)
            else -> onResult()
        }
    }

    @Composable
    override fun rememberSystemDialog(onClosed: () -> Unit): (SystemDialog) -> Unit = { onClosed() }

    @Composable
    override fun rememberFilePicker(onPicked: suspend (Path?) -> Unit): () -> Unit = {}

    @Composable
    override fun rememberTextExport(onDone: (Boolean) -> Unit): (String, String) -> Unit = { _, _ -> onDone(false) }

    @Composable
    override fun rememberTextImport(onText: (String?) -> Unit): () -> Unit = {}

    override fun previewVibration(timings: List<Long>) = Unit
    override fun saveScreenshot(shot: Screenshot): String? = null

    override fun openBluetoothSettings() = openAppSettings()

    override fun showMessage(text: String) = Unit
    override suspend fun shareLogs() = graph.logs.share()
}

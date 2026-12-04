package com.lazydevs.gravel.ui

import androidx.compose.runtime.Composable
import com.lazydevs.gravel.companion.SystemDialog
import com.lazydevs.gravel.core.Screenshot
import com.lazydevs.gravel.ui.config.ConfigState
import kotlinx.io.files.Path

/** A .pbw, .pbz or .pbl another app handed to Gravel; [load] copies it somewhere readable. */
class OpenedFile(val isFirmware: Boolean, val load: suspend () -> Path?)

/** What the shared screens need from the operating system. */
interface GravelPlatform {
    val version: String

    /**
     * A launcher for runtime permissions. [onResult] runs after the system answers. When the system
     * will no longer ask, the app's settings page opens instead, unless [anyGrantSuffices] and one
     * of the permissions was granted.
     */
    @Composable
    fun rememberPermissionRequest(anyGrantSuffices: Boolean = false, onResult: () -> Unit): (List<String>) -> Unit

    /** A launcher for a one-time OS consent dialog. */
    @Composable
    fun rememberSystemDialog(onClosed: () -> Unit): (SystemDialog) -> Unit

    /** A file chooser; the chosen file arrives copied to app storage, or null when unreadable. */
    @Composable
    fun rememberFilePicker(onPicked: suspend (Path?) -> Unit): () -> Unit

    /** Saves text to a file the user chooses; [onDone] reports success. */
    @Composable
    fun rememberTextExport(onDone: (Boolean) -> Unit): (fileName: String, text: String) -> Unit

    /** Reads a text file the user chooses; null when nothing usable was picked. */
    @Composable
    fun rememberTextImport(onText: (String?) -> Unit): () -> Unit

    /** The watch-app settings page an app provides (a web view). */
    @Composable
    fun ConfigPage(title: String, state: ConfigState, onBack: () -> Unit, onPageClosed: (String) -> Unit)

    fun previewVibration(timings: List<Long>)
    fun saveScreenshot(shot: Screenshot): String?
    fun openBluetoothSettings()
    fun showMessage(text: String)
    suspend fun shareLogs()
}

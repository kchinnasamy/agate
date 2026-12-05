package com.lazydevs.gravel.ui

import androidx.compose.runtime.Composable
import com.lazydevs.gravel.companion.SystemDialog
import com.lazydevs.gravel.core.Screenshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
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

    /** False where the phone cannot play a vibration pattern (iOS, Macs); the preview is hidden. */
    val canPreviewVibration: Boolean get() = true
    fun previewVibration(timings: List<Long>)

    /**
     * Saves a watch screenshot and returns where, for a "Saved to" message; an empty string when the
     * platform hands it to its own UI instead (the iOS share sheet), null when it could not.
     */
    fun saveScreenshot(shot: Screenshot): String?
    fun openBluetoothSettings()
    fun showMessage(text: String)

    /** [showMessage] texts the app shows itself, for platforms without system toasts. */
    val messages: Flow<String> get() = emptyFlow()
    suspend fun shareLogs()
}

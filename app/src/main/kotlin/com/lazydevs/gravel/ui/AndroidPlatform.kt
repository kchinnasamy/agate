package com.lazydevs.gravel.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.lazydevs.gravel.companion.SystemDialog
import com.lazydevs.gravel.core.Screenshot
import com.lazydevs.gravel.di.AppGraph
import com.lazydevs.gravel.ui.config.ConfigScreen
import com.lazydevs.gravel.ui.config.ConfigState
import com.lazydevs.gravel.ui.watches.ScreenshotSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path

/** The Android side of [GravelPlatform]: activity-result launchers, intents and system services. */
class AndroidPlatform(private val activity: Activity, private val graph: AppGraph) : GravelPlatform {

    override val version: String =
        runCatching { activity.packageManager.getPackageInfo(activity.packageName, 0).versionName }.getOrNull().orEmpty()

    @Composable
    override fun rememberPermissionRequest(anyGrantSuffices: Boolean, onResult: () -> Unit): (List<String>) -> Unit {
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            onResult()
            if (anyGrantSuffices && result.values.any { it }) return@rememberLauncherForActivityResult
            openSettingsIfSuppressed(result.filterValues { !it }.keys.toList())
        }
        return { permissions -> launcher.launch(permissions.toTypedArray()) }
    }

    @Composable
    override fun rememberSystemDialog(onClosed: () -> Unit): (SystemDialog) -> Unit {
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { onClosed() }
        return { dialog -> launcher.launch(IntentSenderRequest.Builder(dialog).build()) }
    }

    @Composable
    override fun rememberFilePicker(onPicked: suspend (Path?) -> Unit): () -> Unit {
        val scope = rememberCoroutineScope()
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri ?: return@rememberLauncherForActivityResult
            scope.launch { onPicked(graph.pbwFiles.copyToCache(uri)?.let { Path(it.absolutePath) }) }
        }
        return { launcher.launch(arrayOf("*/*")) }
    }

    @Composable
    override fun rememberTextExport(onDone: (Boolean) -> Unit): (String, String) -> Unit {
        val scope = rememberCoroutineScope()
        // The text waits here while the user picks where it goes.
        val pending = remember { arrayOfNulls<String>(1) }
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            val text = pending[0]
            pending[0] = null
            if (uri == null || text == null) return@rememberLauncherForActivityResult
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching { activity.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } != null }.getOrDefault(false)
                }
                onDone(ok)
            }
        }
        return { fileName, text -> pending[0] = text; launcher.launch(fileName) }
    }

    @Composable
    override fun rememberTextImport(onText: (String?) -> Unit): () -> Unit {
        val scope = rememberCoroutineScope()
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri ?: return@rememberLauncherForActivityResult
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching { activity.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()
                }
                onText(text)
            }
        }
        return { launcher.launch(arrayOf("application/json", "text/plain", "*/*")) }
    }

    @Composable
    override fun ConfigPage(title: String, state: ConfigState, onBack: () -> Unit, onPageClosed: (String) -> Unit) =
        ConfigScreen(title = title, state = state, onBack = onBack, onPageClosed = onPageClosed)

    /** Plays a watch vibration pattern on the phone so the user can judge it before saving. */
    override fun previewVibration(timings: List<Long>) {
        val vibrator = activity.getSystemService(android.os.Vibrator::class.java) ?: return
        // Waveform timings start with an "off" slot; the pattern itself starts with "on".
        val waveform = LongArray(timings.size + 1).also { timings.forEachIndexed { i, t -> it[i + 1] = t } }
        vibrator.vibrate(android.os.VibrationEffect.createWaveform(waveform, -1))
    }

    override fun saveScreenshot(shot: Screenshot): String? = ScreenshotSaver(activity.applicationContext).save(shot)

    override fun openBluetoothSettings() {
        runCatching { activity.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    override fun showMessage(text: String) {
        Toast.makeText(activity, text, Toast.LENGTH_SHORT).show()
    }

    override suspend fun shareLogs() {
        val zip = graph.logExporter.export()
        activity.startActivity(graph.logExporter.shareIntent(zip))
    }

    /**
     * After the second refusal Android stops showing the dialog and reports a denial straight away;
     * the only way left to grant is the app's Settings page, so take the user there.
     */
    private fun openSettingsIfSuppressed(denied: List<String>) {
        if (denied.isEmpty() || denied.any { activity.shouldShowRequestPermissionRationale(it) }) return
        activity.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

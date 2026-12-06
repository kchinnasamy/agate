package com.lazydevs.gravel.logging

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.io.files.Path
import java.io.File

/** Adds Android's device info and this process's logcat to the shared log report, and shares it. */
class LogExporter(private val context: Context, private val writer: FileLogWriter) {

    suspend fun export(): File {
        val dir = File(context.cacheDir, "logs/export")
        return File(writeLogReport(writer, Path(dir.path), deviceInfo(), listOf("logcat" to logcat())).toString())
    }

    fun shareIntent(report: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.logs", report)
        return Intent.createChooser(
            Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_SUBJECT, "Gravel logs")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
            null,
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun deviceInfo(): String {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return """
            App: ${info.versionName} (${PackageInfoCompat.getLongVersionCode(info)})
            Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})
            Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})
            Build: ${Build.FINGERPRINT}
        """.trimIndent() + "\n"
    }

    /** An app may read its own logcat without special permission. */
    private fun logcat(): String = runCatching {
        ProcessBuilder("logcat", "-d", "-v", "threadtime", "--pid=${Process.myPid()}")
            .redirectErrorStream(true).start().inputStream.bufferedReader().readText()
    }.getOrElse { "logcat unavailable: $it\n" }
}

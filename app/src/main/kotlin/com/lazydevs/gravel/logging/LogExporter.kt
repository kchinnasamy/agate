package com.lazydevs.gravel.logging

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Bundles the rolling log, a logcat dump of this process and device info into a shareable zip. */
class LogExporter(private val context: Context, private val writer: FileLogWriter) {

    suspend fun export(): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "logs/export").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val zip = File(dir, "gravel-logs-$stamp.zip")
        ZipOutputStream(zip.outputStream().buffered()).use { out ->
            out.putNextEntry(ZipEntry("device.txt")); out.write(deviceInfo().toByteArray()); out.closeEntry()
            writer.files().forEach { f ->
                out.putNextEntry(ZipEntry(f.name)); f.inputStream().use { it.copyTo(out) }; out.closeEntry()
            }
            out.putNextEntry(ZipEntry("logcat.txt")); out.write(logcat().toByteArray()); out.closeEntry()
        }
        zip
    }

    fun shareIntent(zip: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.logs", zip)
        return Intent.createChooser(
            Intent(Intent.ACTION_SEND)
                .setType("application/zip")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_SUBJECT, "Gravel logs")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
            null,
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun deviceInfo(): String {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return """
            App: ${info.versionName} (${info.longVersionCode})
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

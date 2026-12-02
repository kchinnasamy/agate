package com.lazydevs.gravel.logging

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Appends libpebble3's (Kermit) log lines to a small rolling file so they can be exported with a
 * bug report. Two files: the current one and the previous generation. Pure JVM, unit-tested.
 */
class FileLogWriter(
    private val directory: File,
    private val maxBytes: Long = 2L * 1024 * 1024,
    private val minSeverity: Severity = Severity.Debug,
    private val now: () -> Long = System::currentTimeMillis,
) : LogWriter() {

    val current: File get() = File(directory, "gravel.log")
    val previous: File get() = File(directory, "gravel.1.log")
    private val format = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)

    override fun isLoggable(tag: String, severity: Severity): Boolean = severity >= minSeverity

    @Synchronized
    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
        runCatching {
            directory.mkdirs()
            if (current.length() > maxBytes) {
                previous.delete()
                current.renameTo(previous)
            }
            current.appendText(buildString {
                append(format.format(Date(now()))).append(' ')
                append(severity.name.first()).append('/').append(tag).append(": ").append(message)
                throwable?.let { append('\n').append(it.stackTraceToString()) }
                append('\n')
            })
        }
    }

    /** The log files that exist, newest last. */
    fun files(): List<File> = listOf(previous, current).filter { it.exists() }
}

package com.lazydevs.gravel.logging

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.writeString
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Appends libpebble3's (Kermit) log lines to a small rolling file so they can be shared with a
 * bug report. Two files: the current one and the previous generation. Same on Android and iOS.
 */
class FileLogWriter(
    private val directory: Path,
    private val maxBytes: Long = 2L * 1024 * 1024,
    private val minSeverity: Severity = Severity.Debug,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : LogWriter() {

    val current: Path get() = Path(directory, "gravel.log")
    val previous: Path get() = Path(directory, "gravel.1.log")
    private val lock = SynchronizedObject()

    override fun isLoggable(tag: String, severity: Severity): Boolean = severity >= minSeverity

    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
        val line = buildString {
            append(timestamp(now())).append(' ')
            append(severity.name.first()).append('/').append(tag).append(": ").append(message)
            throwable?.let { append('\n').append(it.stackTraceToString()) }
            append('\n')
        }
        synchronized(lock) {
            runCatching {
                SystemFileSystem.createDirectories(directory)
                if (size(current) > maxBytes) {
                    SystemFileSystem.delete(previous, mustExist = false)
                    SystemFileSystem.atomicMove(current, previous)
                }
                SystemFileSystem.sink(current, append = true).buffered().use { it.writeString(line) }
            }
        }
    }

    /** The log files that exist, oldest first. */
    fun files(): List<Path> = listOf(previous, current).filter { SystemFileSystem.exists(it) }

    private fun size(path: Path): Long = SystemFileSystem.metadataOrNull(path)?.size ?: 0L

    private fun timestamp(millis: Long): String {
        val t = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault())
        fun Int.two() = toString().padStart(2, '0')
        val ms = (millis % 1000).toInt().toString().padStart(3, '0')
        return "${t.month.ordinal.plus(1).two()}-${t.day.two()} ${t.hour.two()}:${t.minute.two()}:${t.second.two()}.$ms"
    }
}

package com.lazydevs.gravel.logging

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlin.time.Clock

/**
 * Bundles the rolling log into one plain-text file for a bug report: [header] (app and device),
 * then any platform [extras] such as Android's logcat, then the log itself. Replaces any earlier
 * report in [directory], so only the newest one is ever shared.
 */
suspend fun writeLogReport(
    writer: FileLogWriter,
    directory: Path,
    header: String,
    extras: List<Pair<String, String>> = emptyList(),
): Path = withContext(Dispatchers.IO) {
    SystemFileSystem.createDirectories(directory)
    SystemFileSystem.list(directory).forEach { SystemFileSystem.delete(it, mustExist = false) }
    val t = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    fun Int.two() = toString().padStart(2, '0')
    val report = Path(directory, "gravel-logs-${t.year}${t.month.ordinal.plus(1).two()}${t.day.two()}-${t.hour.two()}${t.minute.two()}${t.second.two()}.txt")
    SystemFileSystem.sink(report).buffered().use { out ->
        out.writeString(header.trimEnd() + "\n")
        (writer.files().map { it.name to read(it) } + extras).forEach { (name, text) ->
            out.writeString("\n===== $name =====\n")
            out.writeString(text)
        }
    }
    report
}

private fun read(path: Path): String = SystemFileSystem.source(path).buffered().use { it.readString() }

package com.lazydevs.gravel.logging

import co.touchlab.kermit.Severity
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FileLogWriterTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun Path.file() = File(toString())

    @Test
    fun `writes one line per entry with time, severity, tag and message`() {
        val w = FileLogWriter(Path(tmp.root.path), now = { 0L })
        w.log(Severity.Info, "hello", "Tag", null)
        w.log(Severity.Error, "boom", "Tag", IllegalStateException("x"))
        val lines = w.current.file().readLines()
        assertTrue(lines[0].endsWith(" I/Tag: hello"), lines[0])
        assertTrue(lines[1].endsWith(" E/Tag: boom"), lines[1])
        assertTrue(lines.any { it.contains("IllegalStateException: x") })
    }

    @Test
    fun `rotates to one previous generation once the file exceeds the limit`() {
        val w = FileLogWriter(Path(tmp.root.path), maxBytes = 200)
        repeat(20) { w.log(Severity.Debug, "x".repeat(30), "T", null) }
        assertTrue(w.previous.file().exists(), "previous generation must exist")
        assertTrue(w.current.file().length() <= 400, "current file restarted")
        assertEquals(listOf(w.previous, w.current), w.files())
    }

    @Test
    fun `respects the minimum severity`() {
        val w = FileLogWriter(Path(tmp.root.path), minSeverity = Severity.Info)
        assertFalse(w.isLoggable("T", Severity.Verbose))
        assertTrue(w.isLoggable("T", Severity.Warn))
    }

    @Test
    fun `report holds the header, the log and the extras, and replaces the previous report`() = runTest {
        val w = FileLogWriter(Path(tmp.root.path, "logs"))
        w.log(Severity.Info, "connected", "Watch", null)
        val dir = Path(tmp.root.path, "export")
        val stale = File(dir.toString()).apply { mkdirs() }.resolve("old.txt").apply { writeText("old") }
        val text = writeLogReport(w, dir, "App: 1.0", listOf("logcat" to "L/line\n")).file().readText()
        assertTrue(text.startsWith("App: 1.0\n"), text)
        assertTrue(text.contains("===== gravel.log =====\n") && text.contains("I/Watch: connected"), text)
        assertTrue(text.indexOf("===== logcat =====") > text.indexOf("I/Watch: connected"), text)
        assertFalse(stale.exists(), "the earlier report is removed")
    }
}

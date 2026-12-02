package com.lazydevs.gravel.logging

import co.touchlab.kermit.Severity
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FileLogWriterTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test
    fun `writes one line per entry with time, severity, tag and message`() {
        val w = FileLogWriter(tmp.root, now = { 0L })
        w.log(Severity.Info, "hello", "Tag", null)
        w.log(Severity.Error, "boom", "Tag", IllegalStateException("x"))
        val lines = w.current.readLines()
        assertTrue(lines[0].endsWith(" I/Tag: hello"), lines[0])
        assertTrue(lines[1].endsWith(" E/Tag: boom"), lines[1])
        assertTrue(lines.any { it.contains("IllegalStateException: x") })
    }

    @Test
    fun `rotates to one previous generation once the file exceeds the limit`() {
        val w = FileLogWriter(tmp.root, maxBytes = 200)
        repeat(20) { w.log(Severity.Debug, "x".repeat(30), "T", null) }
        assertTrue(w.previous.exists(), "previous generation must exist")
        assertTrue(w.current.length() <= 400, "current file restarted")
        assertEquals(listOf(w.previous, w.current), w.files())
    }

    @Test
    fun `respects the minimum severity`() {
        val w = FileLogWriter(tmp.root, minSeverity = Severity.Info)
        assertFalse(w.isLoggable("T", Severity.Verbose))
        assertTrue(w.isLoggable("T", Severity.Warn))
    }
}

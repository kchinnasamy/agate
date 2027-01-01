package com.lazydevs.agate.battery

import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.io.files.Path
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class BatteryHistoryTest {

    @get:Rule val folder = TemporaryFolder()

    private val now = Instant.fromEpochSeconds(1_767_300_000L)
    private val file get() = Path(folder.root.path, "battery", "heartbeats.bin")

    /** A zeroed record of the firmware 4.48 size, sent at [time]; it decodes with every metric at 0. */
    private fun record(time: Instant, size: Int = 573) = ByteArray(size).also { bytes ->
        bytes[0] = 3
        var seconds = time.epochSeconds
        for (i in 1..8) { bytes[i] = seconds.toByte(); seconds = seconds shr 8 }
    }

    private fun history() = BatteryHistory(emptyFlow(), file, TestScope(), now = { now })

    @Test
    fun `records are kept across restarts, and one sent twice is stored once`() {
        val first = history()
        first.add(record(now - 2.hours))
        first.add(record(now - 1.hours))
        first.add(record(now - 1.hours))
        assertEquals(2, first.heartbeats.value.size)
        assertEquals(listOf(now - 2.hours, now - 1.hours), history().heartbeats.value.map { it.time })
    }

    @Test
    fun `a record of a layout Agate can't read yet is stored but not shown`() {
        val history = history()
        history.add(record(now - 1.hours, size = 600))
        assertEquals(emptyList(), history.heartbeats.value)
        assertEquals(600 + 2L, File(file.toString()).length())
    }

    @Test
    fun `records older than the keep period are dropped`() {
        val history = history()
        history.add(record(now - 31.days))
        history.add(record(now - 29.days))
        assertEquals(listOf(now - 29.days), history.heartbeats.value.map { it.time })
    }

    @Test
    fun `a file cut short mid-record starts a new history instead of failing`() {
        history().add(record(now - 1.hours))
        val bytes = File(file.toString()).readBytes()
        File(file.toString()).writeBytes(bytes.copyOf(bytes.size - 10))
        assertEquals(emptyList(), history().heartbeats.value)
    }

    @Test
    fun `a save that fails is logged, and the history keeps working`() {
        // A plain file where the folder should be makes every save fail.
        File(folder.root, "battery").writeText("not a folder")
        val history = history()
        history.add(record(now - 1.hours))
        assertEquals(listOf(now - 1.hours), history.heartbeats.value.map { it.time })
    }

    @Test
    fun `garbage records are kept out without throwing`() {
        val history = history()
        history.add(ByteArray(0))
        history.add(ByteArray(573) { 0x7f })
        history.add(record(now - 1.hours))
        assertEquals(listOf(now - 1.hours), history.heartbeats.value.map { it.time })
    }
}

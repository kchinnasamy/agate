package com.lazydevs.agate.core.heartbeat

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class HeartbeatTest {

    private fun layout(size: Int) = HEARTBEAT_LAYOUTS.getValue(size).single()

    /** Writes a record the way the firmware packs it, filling only the metrics in [values]. */
    private fun record(
        layout: HeartbeatLayout,
        values: Map<String, Long> = emptyMap(),
        scales: Map<String, Int> = emptyMap(),
        strings: Map<String, String> = emptyMap(),
        version: Int = layout.version,
    ): ByteArray {
        val size = 29 + layout.fields.sumOf { if (it.kind == HeartbeatField.Kind.Text) it.length else if (it.kind.name.startsWith("Scaled")) 6 else 4 }
        val buffer = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put(version.toByte())
        buffer.putLong(1_767_300_000L)
        buffer.put(ByteArray(20) { it.toByte() })
        for (field in layout.fields) {
            when (field.kind) {
                HeartbeatField.Kind.Unsigned, HeartbeatField.Kind.Signed, HeartbeatField.Kind.Timer ->
                    buffer.putInt((values[field.key] ?: 0L).toInt())
                HeartbeatField.Kind.ScaledUnsigned, HeartbeatField.Kind.ScaledSigned -> {
                    buffer.putInt((values[field.key] ?: 0L).toInt())
                    buffer.putShort((scales[field.key] ?: 0).toShort())
                }
                HeartbeatField.Kind.Text -> {
                    val bytes = (strings[field.key] ?: "").encodeToByteArray()
                    buffer.put(bytes.copyOf(field.length))
                }
            }
        }
        assertEquals(size, buffer.position(), "the layout must fill the record exactly")
        return buffer.array()
    }

    @Test
    fun `every released layout fills its record size and decodes`() {
        for ((size, layouts) in HEARTBEAT_LAYOUTS) {
            for (layout in layouts) {
                val bytes = record(layout, strings = mapOf("fw_version" to layout.firmware.first()))
                assertEquals(size, bytes.size)
                assertEquals(layout.firmware.first(), Heartbeat.decode(bytes)?.string("fw_version"))
            }
        }
    }

    @Test
    fun `layouts sharing a size are told apart by version, then by the firmware the record names`() {
        val shared = HEARTBEAT_LAYOUTS.values.filter { it.size > 1 }
        for (layouts in shared) {
            for (layout in layouts) {
                val firmware = layout.firmware.last()
                assertEquals(firmware, Heartbeat.decode(record(layout, strings = mapOf("fw_version" to firmware)))?.string("fw_version"))
            }
        }
    }

    @Test
    fun `garbage never throws`() {
        val random = java.util.Random(1)
        for (size in HEARTBEAT_LAYOUTS.keys + listOf(0, 1, 28, 29, 600)) {
            repeat(200) {
                val bytes = ByteArray(size).also(random::nextBytes)
                if (size > 0) bytes[0] = (1 + random.nextInt(3)).toByte()
                Heartbeat.decode(bytes)
            }
        }
    }

    @Test
    fun `a record decodes to the firmware's units`() {
        val heartbeat = Heartbeat.decode(
            record(
                layout(573),
                values = mapOf(
                    "battery_soc_pct" to 8_750,
                    "battery_voltage_delta" to -12,
                    "backlight_on_time_ms" to 61_000,
                    "uptime_s" to 4_000_000_000,
                ),
                scales = mapOf("battery_soc_pct" to 100, "battery_voltage_delta" to 1000),
                strings = mapOf("watchface_name" to "TicToc", "fw_version" to "v4.48.5"),
            ),
        )!!
        assertEquals(Instant.fromEpochSeconds(1_767_300_000L), heartbeat.time)
        assertEquals("000102030405060708090a0b0c0d0e0f10111213", heartbeat.buildId)
        assertEquals(87.5, heartbeat.number("battery_soc_pct"))
        assertEquals(-0.012, heartbeat.number("battery_voltage_delta"))
        assertEquals(61_000.0, heartbeat.number("backlight_on_time_ms"))
        assertEquals(4_000_000_000.0, heartbeat.number("uptime_s"), "unsigned values above Int.MAX_VALUE")
        assertEquals("TicToc", heartbeat.string("watchface_name"))
        assertEquals("v4.48.5", heartbeat.string("fw_version"))
        assertNull(heartbeat.string("watchface_uuid"), "an empty string reads as missing")
    }

    @Test
    fun `an unknown size or version is not decoded`() {
        assertNull(Heartbeat.decode(ByteArray(600)))
        assertNull(Heartbeat.decode(record(layout(573), version = 4)))
    }
}

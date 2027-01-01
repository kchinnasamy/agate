package com.lazydevs.agate.core.heartbeat

import kotlin.time.Instant

/** A released record layout: its version byte, the firmware that wrote it, and its metrics in order. */
internal data class HeartbeatLayout(val version: Int, val firmware: Set<String>, val fields: List<HeartbeatField>)

/** One metric in a heartbeat record; [length] is the byte size of a [Kind.Text] including its NUL. */
internal data class HeartbeatField(val key: String, val kind: Kind, val length: Int = 0) {
    enum class Kind { Unsigned, Signed, Timer, ScaledUnsigned, ScaledSigned, Text }
}

/**
 * The watch's analytics for one heartbeat period (an hour), decoded on the phone. Numbers are in
 * the firmware's units: timers in milliseconds, scaled values already divided by their scale
 * (`battery_soc_pct` 87.5, `battery_voltage` 3.92). Keys are the analytics.def names.
 */
data class Heartbeat(
    /** When the watch closed the period. */
    val time: Instant,
    val buildId: String,
    val numbers: Map<String, Double>,
    val strings: Map<String, String>,
) {
    fun number(key: String): Double? = numbers[key]
    fun string(key: String): String? = strings[key]?.takeIf { it.isNotEmpty() }

    companion object {
        /**
         * Null for a record no released layout fits. Never throws: a record is data from the watch,
         * and a bad one must not take the app down.
         */
        fun decode(record: ByteArray): Heartbeat? = try {
            val candidates = HEARTBEAT_LAYOUTS[record.size].orEmpty().filter { record.isNotEmpty() && it.version == record[0].toInt() }
            val decoded = candidates.map { it to decode(record, it) }
            // Layouts that share a size and version are told apart by the firmware version the record names.
            decoded.singleOrNull()?.second
                ?: decoded.firstOrNull { (layout, heartbeat) -> heartbeat.string("fw_version") in layout.firmware }?.second
        } catch (e: Exception) {
            null
        }

        private fun decode(record: ByteArray, layout: HeartbeatLayout): Heartbeat {
            val reader = Reader(record)
            reader.skip(1)
            val time = Instant.fromEpochSeconds(reader.long())
            val buildId = reader.bytes(BUILD_ID_LENGTH).toHexString()
            val numbers = mutableMapOf<String, Double>()
            val strings = mutableMapOf<String, String>()
            for (field in layout.fields) {
                when (field.kind) {
                    HeartbeatField.Kind.Unsigned, HeartbeatField.Kind.Timer -> numbers[field.key] = reader.uint().toDouble()
                    HeartbeatField.Kind.Signed -> numbers[field.key] = reader.int().toDouble()
                    HeartbeatField.Kind.ScaledUnsigned -> numbers[field.key] = scaled(reader.uint().toDouble(), reader.ushort())
                    HeartbeatField.Kind.ScaledSigned -> numbers[field.key] = scaled(reader.int().toDouble(), reader.ushort())
                    HeartbeatField.Kind.Text -> strings[field.key] = reader.bytes(field.length).decodeToString().substringBefore('\u0000')
                }
            }
            return Heartbeat(time, buildId, numbers, strings)
        }

        private fun scaled(value: Double, scale: Int) = if (scale == 0) value else value / scale

        private const val BUILD_ID_LENGTH = 20
    }
}

/** Little-endian, as the watch's ARM core writes the packed struct. */
private class Reader(private val data: ByteArray) {
    private var offset = 0

    fun skip(count: Int) { offset += count }

    fun bytes(count: Int): ByteArray = data.copyOfRange(offset, offset + count).also { offset += count }

    fun ushort(): Int = (byte(0) or (byte(1) shl 8)).also { offset += 2 }

    fun int(): Int = (byte(0) or (byte(1) shl 8) or (byte(2) shl 16) or (byte(3) shl 24)).also { offset += 4 }

    fun uint(): Long = int().toLong() and 0xFFFF_FFFFL

    fun long(): Long {
        val low = uint()
        val high = uint()
        return low or (high shl 32)
    }

    private fun byte(at: Int) = data[offset + at].toInt() and 0xFF
}

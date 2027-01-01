package com.lazydevs.agate.battery

import co.touchlab.kermit.Logger
import com.lazydevs.agate.core.heartbeat.Heartbeat
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.io.Buffer
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlinx.io.readShortLe
import kotlinx.io.writeShortLe
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * The watch's hourly analytics records, kept on the phone for [keep]. The file holds the raw
 * records (each behind a 2-byte length), so a later Agate that knows a newer layout can still
 * decode ones it couldn't read when they arrived. Nothing here throws: a bad record or a failed
 * save is logged and skipped, since battery history is never worth crashing the app over.
 */
class BatteryHistory(
    records: Flow<ByteArray>,
    private val file: Path,
    scope: CoroutineScope,
    private val keep: Duration = 30.days,
    private val now: () -> Instant = { Clock.System.now() },
) {
    private val lock = SynchronizedObject()
    private val raw = mutableListOf<ByteArray>()
    private val _heartbeats = MutableStateFlow<List<Heartbeat>>(emptyList())

    /** Decoded records, oldest first; a record of an unknown layout is left out. */
    val heartbeats: StateFlow<List<Heartbeat>> = _heartbeats

    init {
        synchronized(lock) {
            raw += read().filter { it.isRecent() }.distinctBy { it.identity() }
            write()
            publish()
        }
        scope.launch {
            records.collect { record ->
                try {
                    add(record)
                } catch (e: Exception) {
                    Logger.withTag(TAG).e(e) { "Could not keep a battery record" }
                }
            }
        }
    }

    fun add(record: ByteArray) = synchronized(lock) {
        // The watch sends a record again when the phone's acknowledgement got lost.
        if (record.size < HEADER_SIZE || raw.any { it.identity() == record.identity() }) return@synchronized
        raw += record
        raw.removeAll { !it.isRecent() }
        write()
        publish()
    }

    private fun publish() {
        _heartbeats.value = raw.mapNotNull(Heartbeat::decode).sortedBy { it.time }
    }

    private fun read(): List<ByteArray> = try {
        if (!SystemFileSystem.exists(file)) {
            emptyList()
        } else {
            SystemFileSystem.source(file).buffered().use { source ->
                buildList {
                    while (!source.exhausted()) {
                        val length = source.readShortLe().toInt() and 0xFFFF
                        add(source.readByteArray(length))
                    }
                }
            }
        }
    } catch (e: Exception) {
        // A write cut short leaves a partial record; start again rather than fail.
        Logger.withTag(TAG).w(e) { "Could not read the battery history; starting a new one" }
        emptyList()
    }

    /** A failed save keeps what's in memory; the next record tries again. */
    private fun write() {
        try {
            file.parent?.let { SystemFileSystem.createDirectories(it) }
            val buffer = Buffer()
            raw.forEach { buffer.writeShortLe(it.size.toShort()); buffer.write(it) }
            val temporary = Path(file.toString() + ".tmp")
            SystemFileSystem.sink(temporary).buffered().use { it.transferFrom(buffer) }
            SystemFileSystem.atomicMove(temporary, file)
        } catch (e: Exception) {
            Logger.withTag(TAG).e(e) { "Could not save the battery history" }
        }
    }

    private fun ByteArray.isRecent() = size >= HEADER_SIZE && now() - timeOf(this) < keep

    /** Send time plus firmware build: the same for a record sent twice, different otherwise. */
    private fun ByteArray.identity(): List<Byte> = copyOfRange(0, HEADER_SIZE).asList()

    private companion object {
        /** Version byte, 8-byte time, 20-byte build id: the same in every layout. */
        const val HEADER_SIZE = 29
        const val TAG = "AgateBattery"

        fun timeOf(record: ByteArray): Instant {
            var seconds = 0L
            for (i in 8 downTo 1) seconds = (seconds shl 8) or (record[i].toLong() and 0xFF)
            return Instant.fromEpochSeconds(seconds)
        }
    }
}

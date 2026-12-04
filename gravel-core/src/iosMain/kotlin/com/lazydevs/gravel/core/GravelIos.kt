package com.lazydevs.gravel.core

import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/** Something Swift can stop; returned by every observe call. */
class Subscription internal constructor(private val job: Job) {
    fun cancel() = job.cancel()
}

/**
 * The Swift-facing entry point. Kotlin flows and suspend functions are awkward from Swift, so
 * this wraps [GravelConnection] in plain callbacks delivered on the main thread.
 */
class GravelIos {
    private val scope = MainScope()
    val connection: GravelConnection = createGravelConnection()

    /** Call once at app start, before observing anything. */
    fun start() = connection.init()

    fun observeWatches(onChange: (List<WatchSummary>) -> Unit): Subscription = observe(connection.watches, onChange)
    fun observeScanning(onChange: (Boolean) -> Unit): Subscription = observe(connection.isScanning, onChange)
    fun observeBluetooth(onChange: (Boolean) -> Unit): Subscription = observe(connection.bluetoothOn, onChange)

    fun startScan() = connection.startScan()
    fun stopScan() = connection.stopScan()
    fun connect(id: String) = connection.connect(id)
    fun disconnect(id: String) = connection.disconnect(id)
    fun forget(id: String) = connection.forget(id)

    /** A Pebble emulator reached over TCP, e.g. "localhost:12344", for testing without Bluetooth. */
    fun addEmulator(address: String) = connection.lib.addQemuWatch(address, connect = true)

    fun close() = scope.cancel()

    private fun <T> observe(flow: Flow<T>, onChange: (T) -> Unit): Subscription =
        Subscription(flow.onEach(onChange).launchIn(scope))
}

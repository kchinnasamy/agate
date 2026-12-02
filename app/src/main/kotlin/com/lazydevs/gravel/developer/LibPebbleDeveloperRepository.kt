package com.lazydevs.gravel.developer

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.lazydevs.gravel.core.GravelConnection
import io.rebble.libpebblecommon.connection.ConnectedPebbleDevice
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.net.Inet4Address
import java.net.NetworkInterface

class LibPebbleDeveloperRepository(
    private val context: Context,
    private val connection: GravelConnection,
) : DeveloperRepository {

    private val connectedWatch: Flow<ConnectedPebbleDevice?> =
        connection.devices.map { it.filterIsInstance<ConnectedPebbleDevice>().firstOrNull() }.distinctUntilChanged()

    override val watchConnected: Flow<Boolean> = connectedWatch.map { it != null }

    override val active: Flow<Boolean> = connectedWatch.flatMapLatest { it?.devConnectionActive ?: flowOf(false) }

    override val error: Flow<String?> = connectedWatch.flatMapLatest { it?.devConnectionError ?: flowOf(null) }

    override val phoneAddress: Flow<String?> = networkChanges().map { wifiAddress() }.distinctUntilChanged()

    override suspend fun start() {
        connection.devices.first().filterIsInstance<ConnectedPebbleDevice>().firstOrNull()?.startDevConnection(forceLan = true)
    }

    override suspend fun stop() {
        connection.devices.first().filterIsInstance<ConnectedPebbleDevice>().firstOrNull()?.stopDevConnection()
    }

    private fun wifiAddress(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().asSequence()
            .filter { it.isUp && it.name.startsWith("wlan") }
            .flatMap { it.inetAddresses.asSequence() }
            .filterIsInstance<Inet4Address>()
            .firstOrNull()?.hostAddress
    }.getOrNull()

    private fun networkChanges(): Flow<Unit> = callbackFlow {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(Unit) }
            override fun onLost(network: Network) { trySend(Unit) }
        }
        val request = NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
        cm.registerNetworkCallback(request, callback)
        awaitClose { cm.unregisterNetworkCallback(callback) }
    }.onStart { emit(Unit) }
}

package com.lazydevs.gravel.companion

import android.companion.AssociationInfo
import android.companion.AssociationRequest
import android.companion.BluetoothDeviceFilter
import android.companion.CompanionDeviceManager
import android.companion.ObservingDevicePresenceRequest
import android.content.Context
import android.content.IntentSender
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.lazydevs.gravel.core.GravelConnection
import io.rebble.libpebblecommon.connection.KnownPebbleDevice
import io.rebble.libpebblecommon.connection.PebbleBleIdentifier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class AndroidCompanionLink(
    private val context: Context,
    private val connection: GravelConnection,
) : CompanionLink {

    private val cdm: CompanionDeviceManager?
        get() = context.getSystemService(CompanionDeviceManager::class.java)

    override val isLinked: Boolean
        get() = runCatching {
            val manager = cdm ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) manager.myAssociations.isNotEmpty()
            else @Suppress("DEPRECATION") manager.associations.isNotEmpty()
        }.getOrDefault(false)

    override suspend fun requestLink(address: String?): IntentSender? {
        val manager = cdm ?: return null
        if (isLinked) return null
        val mac = address ?: knownWatchAddress() ?: run { Log.w(TAG, "no paired BLE watch to link"); return null }
        // A classic device filter by address matches the already-bonded watch straight from the
        // bonded-device list: no scan, so it works while the watch is connected (an LE scan never
        // sees it, since a connected Pebble does not advertise). Same trick as the Core app uses.
        val request = AssociationRequest.Builder()
            .setSingleDevice(true)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setDeviceProfile(AssociationRequest.DEVICE_PROFILE_WATCH)
            }
            .addDeviceFilter(BluetoothDeviceFilter.Builder().setAddress(mac).build())
            .build()
        return try {
            associate(manager, request)
        } catch (e: Exception) {
            // Any refusal (missing permission on some ROMs, no CDM) just means no link; dictation
            // still works, it only has to be re-enabled by hand after reboots.
            Log.w(TAG, "companion association unavailable: $e")
            null
        }
    }

    private suspend fun associate(manager: CompanionDeviceManager, request: AssociationRequest): IntentSender? =
        suspendCancellableCoroutine { cont ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.associate(request, context.mainExecutor, object : CompanionDeviceManager.Callback() {
                    override fun onAssociationPending(intentSender: IntentSender) {
                        if (cont.isActive) cont.resume(intentSender)
                    }
                    override fun onAssociationCreated(associationInfo: AssociationInfo) {
                        if (cont.isActive) cont.resume(null)
                    }
                    override fun onFailure(error: CharSequence?) {
                        Log.w(TAG, "association failed: $error")
                        if (cont.isActive) cont.resume(null)
                    }
                })
            } else {
                @Suppress("DEPRECATION")
                manager.associate(request, object : CompanionDeviceManager.Callback() {
                    @Deprecated("Deprecated in Java")
                    override fun onDeviceFound(intentSender: IntentSender) {
                        if (cont.isActive) cont.resume(intentSender)
                    }
                    override fun onFailure(error: CharSequence?) {
                        Log.w(TAG, "association failed: $error")
                        if (cont.isActive) cont.resume(null)
                    }
                }, Handler(Looper.getMainLooper()))
            }
        }

    override suspend fun onLinkDialogClosed() {
        connection.reconnectDropped()
        observePresence()
    }

    override fun observePresence() {
        val manager = cdm ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                manager.myAssociations.forEach { info ->
                    manager.startObservingDevicePresence(
                        ObservingDevicePresenceRequest.Builder().setAssociationId(info.id).build(),
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.myAssociations.forEach { info ->
                    info.deviceMacAddress?.let { @Suppress("DEPRECATION") manager.startObservingDevicePresence(it.toString()) }
                }
            } else {
                @Suppress("DEPRECATION")
                manager.associations.forEach { manager.startObservingDevicePresence(it) }
            }
            Log.i(TAG, "observing device presence")
        }.onFailure { Log.w(TAG, "observing presence unavailable: $it") }
    }

    /** The library's device objects, not the UI summaries: only those carry the Bluetooth address. */
    private suspend fun knownWatchAddress(): String? =
        connection.devices.first()
            .filterIsInstance<KnownPebbleDevice>()
            .mapNotNull { (it.identifier as? PebbleBleIdentifier)?.macAddress }
            .firstOrNull()

    private companion object {
        const val TAG = "GravelCompanion"
    }
}

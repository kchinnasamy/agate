@file:OptIn(kotlin.uuid.ExperimentalUuidApi::class)

package com.lazydevs.gravel

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import io.rebble.libpebblecommon.connection.ConnectedPebbleDevice
import io.rebble.libpebblecommon.connection.ConnectingPebbleDevice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MainActivity : Activity() {

    private val ui = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        status = TextView(this).apply { textSize = 16f }
        val rescan = Button(this).apply {
            text = "Rescan"
            setOnClickListener { gravelLibApp().startBleScan() }
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 96, 48, 48)
            addView(TextView(this@MainActivity).apply {
                text = "Gravel"
                textSize = 28f
                gravity = Gravity.CENTER
            })
            addView(TextView(this@MainActivity).apply {
                text = "Keeps your Pebble connected — no account, no cloud."
                gravity = Gravity.CENTER
                setPadding(0, 16, 0, 40)
            })
            addView(status)
            addView(rescan)
        }
        setContentView(root)

        requestPermissions(requiredPermissions(), 1)
        observeWatches()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Start the foreground service that owns the connection for the lifetime of the app.
        GravelConnectionService.start(this)
    }

    private fun observeWatches() {
        ui.launch {
            gravelLibApp().watches.collect { devices ->
                status.text = when {
                    devices.any { it is ConnectedPebbleDevice } ->
                        "Connected: " + devices.filterIsInstance<ConnectedPebbleDevice>().joinToString { it.name }
                    devices.any { it is ConnectingPebbleDevice } -> "Connecting…"
                    devices.isNotEmpty() -> "Found ${devices.size} watch(es) — connecting…"
                    else -> "Searching for your watch…"
                }
            }
        }
    }

    private fun gravelLibApp() = (application as GravelApp).lib

    private fun requiredPermissions(): Array<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_SCAN)
            add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    override fun onDestroy() {
        ui.cancel()
        super.onDestroy()
    }
}

package com.lazydevs.agate.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lazydevs.agate.appGraph
import com.lazydevs.agate.R
import com.lazydevs.agate.voice.rebble.RebbleVoice
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import android.widget.Toast
import com.lazydevs.agate.apps.PebbleFileKind
import com.lazydevs.agate.connection.AgateConnectionService
import com.lazydevs.agate.ui.theme.AgateTheme
import kotlinx.io.files.Path

class MainActivity : ComponentActivity() {

    /** A .pbw or .pbz handed to us via ACTION_VIEW, consumed by the Apps or Firmware screen. */
    private var openedFile by mutableStateOf<OpenedFile?>(null)

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            // Start the foreground service that owns the connection for the lifetime of the app.
            AgateConnectionService.start(this)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // A task opened from a .pbw keeps that intent: Android hands it over again when it recreates
        // the activity or the user reopens Agate from Recents, which would install the file again.
        val freshIntent = savedInstanceState == null &&
            intent?.flags?.and(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0
        openedFile = if (freshIntent) intent?.openedFile() else null
        if (freshIntent) intent?.let(::handleRebbleSignIn)
        setContent {
            val platform = remember { AndroidPlatform(this, appGraph) }
            AgateTheme {
                AgateApp(appGraph, platform, openedFile = openedFile, onOpenedFileConsumed = { openedFile = null })
            }
        }
        permissionLauncher.launch(requiredPermissions())
    }

    override fun onResume() {
        super.onResume()
        // Android only lets the microphone service start while Agate is visible; the connection
        // notification asks the user to open Agate when dictation is off.
        appGraph.voiceStatus.restoreIfWanted()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.openedFile()?.let { openedFile = it }
        handleRebbleSignIn(intent)
    }

    /** Rebble's sign-in page hands its answer back as a pebble:// link; the Dictation screen shows the outcome. */
    private fun handleRebbleSignIn(intent: Intent) {
        val link = intent.data?.takeIf { intent.action == Intent.ACTION_VIEW && it.scheme == "pebble" }?.toString() ?: return
        lifecycleScope.launch {
            val message = when (val result = appGraph.rebbleVoice.signIn(link)) {
                is RebbleVoice.SignInResult.Done -> getString(if (result.hasVoice) R.string.rebble_signed_in else R.string.rebble_signed_in_no_voice)
                RebbleVoice.SignInResult.NotASignInLink -> getString(R.string.rebble_sign_in_bad_link)
                is RebbleVoice.SignInResult.Failed -> getString(R.string.rebble_sign_in_failed)
            }
            Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
        }
    }

    private fun Intent.openedFile(): OpenedFile? {
        val uri: Uri = data?.takeIf { action == Intent.ACTION_VIEW && it.scheme != "pebble" } ?: return null
        val kind = appGraph.pbwFiles.kindOf(uri) ?: return null
        return OpenedFile(isFirmware = kind == PebbleFileKind.Pbz) {
            appGraph.pbwFiles.copyToCache(uri)?.let { Path(it.absolutePath) }
        }
    }

    /**
     * Only what the connection itself needs. Weather, calendar, calls and dictation ask from their
     * own rows. Below Android 12 a BLE scan needs location; from 12 on the scan permission is
     * declared neverForLocation, so location is asked only when the weather wants it.
     */
    private fun requiredPermissions(): Array<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_SCAN)
            add(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()
}

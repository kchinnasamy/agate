package com.lazydevs.gravel.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lazydevs.gravel.appGraph
import com.lazydevs.gravel.connection.GravelConnectionService
import com.lazydevs.gravel.ui.home.HomeScreen
import com.lazydevs.gravel.ui.home.HomeViewModel
import com.lazydevs.gravel.ui.theme.GravelTheme

class MainActivity : ComponentActivity() {

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            // Start the foreground service that owns the connection for the lifetime of the app.
            GravelConnectionService.start(this)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            GravelTheme {
                val graph = appGraph
                val viewModel: HomeViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { HomeViewModel(graph.connection, graph.notificationsStatus) }
                    },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()

                // Grants change in Settings / system dialogs; re-read each time we come back.
                LifecycleResumeEffect(Unit) {
                    viewModel.refreshGrants()
                    onPauseOrDispose { }
                }

                HomeScreen(
                    state = state,
                    onRescan = viewModel::rescan,
                    onGrantNotifications = viewModel::requestNotificationAccess,
                    onSendTestNotification = viewModel::sendTestNotification,
                )
            }
        }

        permissionLauncher.launch(requiredPermissions())
    }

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
}

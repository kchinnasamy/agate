package com.lazydevs.gravel.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.lazydevs.gravel.appGraph
import com.lazydevs.gravel.connection.GravelConnectionService
import com.lazydevs.gravel.di.AppGraph
import com.lazydevs.gravel.ui.home.HomeScreen
import com.lazydevs.gravel.ui.home.HomeViewModel
import com.lazydevs.gravel.ui.calendar.CalendarScreen
import com.lazydevs.gravel.ui.calendar.CalendarViewModel
import com.lazydevs.gravel.ui.navigation.CalendarRoute
import com.lazydevs.gravel.ui.navigation.HomeRoute
import com.lazydevs.gravel.ui.navigation.NotificationAppDetailRoute
import com.lazydevs.gravel.ui.navigation.NotificationAppsRoute
import com.lazydevs.gravel.ui.navigation.WatchesRoute
import com.lazydevs.gravel.ui.watches.WatchesScreen
import com.lazydevs.gravel.ui.watches.WatchesViewModel
import com.lazydevs.gravel.ui.notificationapps.AppDetailScreen
import com.lazydevs.gravel.ui.notificationapps.AppDetailViewModel
import com.lazydevs.gravel.ui.notificationapps.NotificationAppsScreen
import com.lazydevs.gravel.ui.notificationapps.NotificationAppsViewModel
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
        setContent { GravelTheme { GravelNavHost(appGraph) } }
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

/** Navigation 3: a saveable back stack of route keys; each entry gets its own ViewModel store. */
@Composable
private fun GravelNavHost(graph: AppGraph) {
    val backStack = rememberNavBackStack(HomeRoute)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<HomeRoute> {
                HomeEntry(
                    graph,
                    onManageWatches = { backStack.add(WatchesRoute) },
                    onManageNotifications = { backStack.add(NotificationAppsRoute) },
                    onManageCalendar = { backStack.add(CalendarRoute) },
                )
            }
            entry<NotificationAppsRoute> {
                NotificationAppsEntry(
                    graph,
                    onBack = { backStack.removeLastOrNull() },
                    onAppClick = { backStack.add(NotificationAppDetailRoute(it)) },
                )
            }
            entry<NotificationAppDetailRoute> { route ->
                AppDetailEntry(graph, route.packageName, onBack = { backStack.removeLastOrNull() })
            }
            entry<CalendarRoute> {
                CalendarEntry(graph, onBack = { backStack.removeLastOrNull() })
            }
            entry<WatchesRoute> {
                WatchesEntry(graph, onBack = { backStack.removeLastOrNull() })
            }
        },
    )
}

@Composable
private fun HomeEntry(
    graph: AppGraph,
    onManageWatches: () -> Unit,
    onManageNotifications: () -> Unit,
    onManageCalendar: () -> Unit,
) {
    val viewModel: HomeViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                HomeViewModel(
                    graph.connection, graph.notificationsStatus, graph.calendarAccess,
                    graph.voiceStatus, graph.companionLink, graph.callAccess,
                )
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.onCalendarPermissionResult() }
    val voicePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { viewModel.onVoicePermissionResult() }
    val callPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.onCallPermissionResult() }
    val companionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { viewModel.onCompanionLinkResult() }
    LaunchedEffect(viewModel) {
        viewModel.linkRequests.collect { companionLauncher.launch(IntentSenderRequest.Builder(it).build()) }
    }

    // Grants change in Settings / system dialogs; re-read each time we come back.
    LifecycleResumeEffect(Unit) {
        viewModel.refreshGrants()
        onPauseOrDispose { }
    }

    HomeScreen(
        state = state,
        onManageWatches = onManageWatches,
        onGrantNotifications = viewModel::requestNotificationAccess,
        onManageNotifications = onManageNotifications,
        onSendTestNotification = viewModel::sendTestNotification,
        onGrantCalendar = { calendarPermissionLauncher.launch(viewModel.calendarPermissions.toTypedArray()) },
        onManageCalendar = onManageCalendar,
        onEnableDictation = { voicePermissionLauncher.launch(viewModel.voicePermission) },
        onGrantCalls = { callPermissionLauncher.launch(viewModel.callPermissions.toTypedArray()) },
    )
}

@Composable
private fun WatchesEntry(graph: AppGraph, onBack: () -> Unit) {
    val viewModel: WatchesViewModel = viewModel(
        factory = viewModelFactory { initializer { WatchesViewModel(graph.connection) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    WatchesScreen(
        state = state,
        onBack = onBack,
        onToggleScan = viewModel::toggleScan,
        onConnect = viewModel::connect,
        onDisconnect = viewModel::disconnect,
        onForget = viewModel::forget,
        onPair = viewModel::connect,
    )
}

@Composable
private fun CalendarEntry(graph: AppGraph, onBack: () -> Unit) {
    val viewModel: CalendarViewModel = viewModel(
        factory = viewModelFactory { initializer { CalendarViewModel(graph.calendar, graph.libPebble) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    CalendarScreen(
        state = state,
        onBack = onBack,
        onRemindersChange = viewModel::setReminders,
        onCalendarEnabledChange = viewModel::setCalendarEnabled,
    )
}

@Composable
private fun NotificationAppsEntry(graph: AppGraph, onBack: () -> Unit, onAppClick: (String) -> Unit) {
    val viewModel: NotificationAppsViewModel = viewModel(
        factory = viewModelFactory { initializer { NotificationAppsViewModel(graph.notificationApps, graph.libPebble) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    NotificationAppsScreen(
        state = state,
        onBack = onBack,
        onQueryChange = viewModel::setQuery,
        onSendNotificationsChange = viewModel::setSendNotifications,
        onRespectDoNotDisturbChange = viewModel::setRespectDoNotDisturb,
        onAppEnabledChange = viewModel::setAppEnabled,
        onAppClick = onAppClick,
    )
}

@Composable
private fun AppDetailEntry(graph: AppGraph, packageName: String, onBack: () -> Unit) {
    val viewModel: AppDetailViewModel = viewModel(
        key = packageName,
        factory = viewModelFactory { initializer { AppDetailViewModel(packageName, graph.notificationApps) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    AppDetailScreen(
        state = state,
        onBack = onBack,
        onEnabledChange = viewModel::setEnabled,
        onChannelEnabledChange = viewModel::setChannelEnabled,
        onAllowDuplicatesChange = viewModel::setAllowDuplicates,
        onSendImagesChange = viewModel::setSendImages,
        onOnlyNotifiedChange = viewModel::setOnlyNotified,
    )
}

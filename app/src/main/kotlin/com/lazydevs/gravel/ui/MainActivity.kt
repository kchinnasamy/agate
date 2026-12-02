package com.lazydevs.gravel.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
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
import com.lazydevs.gravel.R
import com.lazydevs.gravel.appGraph
import com.lazydevs.gravel.connection.GravelConnectionService
import com.lazydevs.gravel.di.AppGraph
import com.lazydevs.gravel.ui.home.HomeScreen
import com.lazydevs.gravel.ui.home.HomeViewModel
import com.lazydevs.gravel.ui.calendar.CalendarScreen
import com.lazydevs.gravel.ui.calendar.CalendarViewModel
import com.lazydevs.gravel.ui.apps.AppsContent
import com.lazydevs.gravel.ui.apps.AppsScreen
import com.lazydevs.gravel.ui.apps.AppsViewModel
import com.lazydevs.gravel.ui.navigation.AppsRoute
import com.lazydevs.gravel.ui.config.ConfigScreen
import com.lazydevs.gravel.ui.config.ConfigViewModel
import com.lazydevs.gravel.ui.navigation.CalendarRoute
import com.lazydevs.gravel.ui.developer.DeveloperScreen
import com.lazydevs.gravel.ui.developer.DeveloperViewModel
import com.lazydevs.gravel.ui.navigation.ConfigRoute
import com.lazydevs.gravel.ui.navigation.DeveloperRoute
import com.lazydevs.gravel.ui.navigation.FirmwareRoute
import com.lazydevs.gravel.ui.navigation.WatchSettingsRoute
import com.lazydevs.gravel.ui.navigation.WeatherRoute
import com.lazydevs.gravel.ui.navigation.StoreRoute
import com.lazydevs.gravel.ui.navigation.StoreCollectionRoute
import com.lazydevs.gravel.ui.navigation.StoreAppRoute
import com.lazydevs.gravel.ui.store.StoreAppScreen
import com.lazydevs.gravel.ui.store.StoreAppViewModel
import com.lazydevs.gravel.ui.store.StoreCollectionScreen
import com.lazydevs.gravel.ui.store.StoreCollectionViewModel
import com.lazydevs.gravel.ui.store.StoreScreen
import com.lazydevs.gravel.ui.store.StoreViewModel
import com.lazydevs.gravel.ui.weather.WeatherScreen
import com.lazydevs.gravel.ui.weather.WeatherViewModel
import com.lazydevs.gravel.ui.firmware.FirmwareScreen
import com.lazydevs.gravel.ui.firmware.FirmwareViewModel
import com.lazydevs.gravel.ui.settings.WatchSettingsScreen
import com.lazydevs.gravel.ui.settings.WatchSettingsViewModel
import com.lazydevs.gravel.apps.PebbleFileKind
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

    /** A .pbw handed to us via ACTION_VIEW, consumed by the Apps screen. */
    private var pendingPbw by mutableStateOf<Uri?>(null)

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            // Start the foreground service that owns the connection for the lifetime of the app.
            GravelConnectionService.start(this)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingPbw = intent?.pbwUri()
        setContent {
            GravelTheme {
                GravelNavHost(appGraph, pendingPbw = pendingPbw, onPbwConsumed = { pendingPbw = null })
            }
        }
        permissionLauncher.launch(requiredPermissions())
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.pbwUri()?.let { pendingPbw = it }
    }

    private fun Intent.pbwUri(): Uri? =
        data?.takeIf { action == Intent.ACTION_VIEW && appGraph.pbwFiles.kindOf(it) != null }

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
private fun GravelNavHost(graph: AppGraph, pendingPbw: Uri?, onPbwConsumed: () -> Unit) {
    val backStack = rememberNavBackStack(HomeRoute)
    // A shared .pbw opens the Apps screen, a .pbz the Firmware screen; each performs the install.
    LaunchedEffect(pendingPbw) {
        val uri = pendingPbw ?: return@LaunchedEffect
        val target = if (graph.pbwFiles.kindOf(uri) == PebbleFileKind.Pbz) FirmwareRoute else AppsRoute
        if (backStack.lastOrNull() != target) backStack.add(target)
    }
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
                    onOpenSettings = { backStack.add(WatchSettingsRoute) },
                    onOpenFirmware = { backStack.add(FirmwareRoute) },
                    onConfigure = { id, title -> backStack.add(ConfigRoute(id, title)) },
                    onOpenDeveloper = { backStack.add(DeveloperRoute) },
                    onManageNotifications = { backStack.add(NotificationAppsRoute) },
                    onManageCalendar = { backStack.add(CalendarRoute) },
                    onOpenWeather = { backStack.add(WeatherRoute) },
                    onOpenStore = { backStack.add(StoreRoute) },
                )
            }
            entry<StoreRoute> {
                val viewModel: StoreViewModel = viewModel(factory = viewModelFactory { initializer { StoreViewModel(graph.storeRepository) } })
                val state by viewModel.state.collectAsStateWithLifecycle()
                StoreScreen(
                    state = state,
                    onBack = { backStack.removeLastOrNull() },
                    onKind = viewModel::setKind,
                    onQuery = viewModel::setQuery,
                    onSource = viewModel::selectSource,
                    onRetry = viewModel::retry,
                    onOpenApp = { backStack.add(StoreAppRoute(it)) },
                    onOpenCollection = { title, url -> backStack.add(StoreCollectionRoute(title, url)) },
                )
            }
            entry<StoreCollectionRoute> { route ->
                val viewModel: StoreCollectionViewModel = viewModel(
                    key = route.url,
                    factory = viewModelFactory { initializer { StoreCollectionViewModel(graph.storeRepository, route.url) } },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                StoreCollectionScreen(route.title, state, onBack = { backStack.removeLastOrNull() }, onLoadMore = viewModel::loadMore, onOpenApp = { backStack.add(StoreAppRoute(it)) })
            }
            entry<StoreAppRoute> { route ->
                val viewModel: StoreAppViewModel = viewModel(
                    key = route.id,
                    factory = viewModelFactory { initializer { StoreAppViewModel(graph.storeRepository, graph.lockerRepository, route.id) } },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                StoreAppScreen(state, onBack = { backStack.removeLastOrNull() }, onInstall = viewModel::install, onMessageShown = viewModel::messageShown)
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
                WatchesEntry(
                    graph,
                    onBack = { backStack.removeLastOrNull() },
                    onSettings = { backStack.add(WatchSettingsRoute) },
                    onFirmware = { backStack.add(FirmwareRoute) },
                )
            }
            entry<AppsRoute> {
                AppsEntry(
                    graph, pendingPbw, onPbwConsumed,
                    onBack = { backStack.removeLastOrNull() },
                    onConfigure = { id, title -> backStack.add(ConfigRoute(id, title)) },
                )
            }
            entry<ConfigRoute> { route ->
                ConfigEntry(graph, route, onBack = { backStack.removeLastOrNull() })
            }
            entry<DeveloperRoute> {
                DeveloperEntry(graph, onBack = { backStack.removeLastOrNull() })
            }
            entry<WatchSettingsRoute> {
                WatchSettingsEntry(graph, onBack = { backStack.removeLastOrNull() })
            }
            entry<WeatherRoute> {
                val viewModel: WeatherViewModel = viewModel(
                    factory = viewModelFactory { initializer { WeatherViewModel(graph.weatherRepository) } },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                WeatherScreen(state, onBack = { backStack.removeLastOrNull() }, onEnabledChange = viewModel::setEnabled, onRefresh = viewModel::refresh)
            }
            entry<FirmwareRoute> {
                FirmwareEntry(graph, pendingPbw, onPbwConsumed, onBack = { backStack.removeLastOrNull() })
            }
        },
    )
}

@Composable
private fun HomeEntry(
    graph: AppGraph,
    onManageWatches: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFirmware: () -> Unit,
    onConfigure: (String, String) -> Unit,
    onOpenDeveloper: () -> Unit,
    onManageNotifications: () -> Unit,
    onManageCalendar: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenStore: () -> Unit,
) {
    val viewModel: HomeViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                HomeViewModel(
                    graph.connection, graph.notificationsStatus, graph.calendarAccess,
                    graph.voiceStatus, graph.companionLink, graph.callAccess,
                    graph.weatherAccess, graph.weatherRepository,
                )
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.onCalendarPermissionResult() }
    val weatherPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.onWeatherPermissionResult() }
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

    val context = LocalContext.current
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() }
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    HomeScreen(
        version = version,
        state = state,
        onManageWatches = onManageWatches,
        onOpenSettings = onOpenSettings,
        onOpenFirmware = onOpenFirmware,
        onOpenDeveloper = onOpenDeveloper,
        onOpenSource = { uriHandler.openUri(SOURCE_URL) },
        appsTab = {
            val appsViewModel = rememberAppsViewModel(graph)
            val appsState by appsViewModel.state.collectAsStateWithLifecycle()
            AppsContent(
                state = appsState, onLaunch = appsViewModel::launch, onRemove = appsViewModel::remove,
                onConfigure = onConfigure, onMessageShown = appsViewModel::messageShown, onOpenStore = onOpenStore,
            )
        },
        onGrantNotifications = viewModel::requestNotificationAccess,
        onManageNotifications = onManageNotifications,
        onSendTestNotification = viewModel::sendTestNotification,
        onGrantCalendar = { calendarPermissionLauncher.launch(viewModel.calendarPermissions.toTypedArray()) },
        onManageCalendar = onManageCalendar,
        onEnableDictation = { voicePermissionLauncher.launch(viewModel.voicePermission) },
        onGrantCalls = { callPermissionLauncher.launch(viewModel.callPermissions.toTypedArray()) },
        onGrantWeather = { weatherPermissionLauncher.launch(viewModel.weatherPermissions.toTypedArray()) },
        onOpenWeather = onOpenWeather,
    )
}

@Composable
private fun rememberAppsViewModel(graph: AppGraph): AppsViewModel {
    val context = LocalContext.current
    return viewModel(
        factory = viewModelFactory {
            initializer {
                AppsViewModel(
                    graph.lockerRepository,
                    AppsViewModel.Strings(
                        installed = { context.getString(R.string.apps_installed, it) },
                        installFailed = { context.getString(R.string.apps_install_failed, it) },
                        removed = { context.getString(R.string.apps_removed, it) },
                        removeFailed = { context.getString(R.string.apps_remove_failed, it) },
                        unreadable = { context.getString(R.string.apps_unreadable) },
                    ),
                )
            }
        },
    )
}

private const val SOURCE_URL = "https://github.com/kchinnasamy/gravel"

@Composable
private fun AppsEntry(
    graph: AppGraph,
    pendingPbw: Uri?,
    onPbwConsumed: () -> Unit,
    onBack: () -> Unit,
    onConfigure: (String, String) -> Unit,
) {
    val viewModel = rememberAppsViewModel(graph)
    LaunchedEffect(pendingPbw) {
        val uri = pendingPbw ?: return@LaunchedEffect
        // Hand the work to the view model before clearing the trigger: clearing recomposes and
        // cancels this effect, which must not take the install down with it.
        viewModel.installFrom { graph.pbwFiles.copyToCache(uri) }
        onPbwConsumed()
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    AppsScreen(
        state = state,
        onBack = onBack,
        onLaunch = viewModel::launch,
        onRemove = viewModel::remove,
        onConfigure = onConfigure,
        onMessageShown = viewModel::messageShown,
    )
}

@Composable
private fun DeveloperEntry(graph: AppGraph, onBack: () -> Unit) {
    val context = LocalContext.current
    val viewModel: DeveloperViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                DeveloperViewModel(graph.developerRepository) {
                    val zip = graph.logExporter.export()
                    context.startActivity(graph.logExporter.shareIntent(zip))
                }
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    DeveloperScreen(state = state, onBack = onBack, onDevConnectionChange = viewModel::setDevConnection, onExportLogs = viewModel::exportLogs)
}

@Composable
private fun ConfigEntry(graph: AppGraph, route: ConfigRoute, onBack: () -> Unit) {
    val viewModel: ConfigViewModel = viewModel(
        key = route.appId,
        factory = viewModelFactory { initializer { ConfigViewModel(route.appId, graph.lockerRepository) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    ConfigScreen(title = route.title, state = state, onBack = onBack, onPageClosed = viewModel::pageClosed)
}

@Composable
private fun WatchesEntry(graph: AppGraph, onBack: () -> Unit, onSettings: () -> Unit, onFirmware: () -> Unit) {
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
        onSettings = onSettings,
        onFirmware = onFirmware,
    )
}

@Composable
private fun WatchSettingsEntry(graph: AppGraph, onBack: () -> Unit) {
    val viewModel: WatchSettingsViewModel = viewModel(
        factory = viewModelFactory { initializer { WatchSettingsViewModel(graph.watchSettingsRepository) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    WatchSettingsScreen(
        state = state, onBack = onBack,
        onToggle = viewModel::setToggle, onChoice = viewModel::setChoice, onNumber = viewModel::setNumber,
        onColor = viewModel::setColor, onNotificationVibe = viewModel::setNotificationVibe, onCalendarVibe = viewModel::setCalendarVibe,
    )
}

@Composable
private fun FirmwareEntry(graph: AppGraph, pendingPbz: Uri?, onPbzConsumed: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val viewModel: FirmwareViewModel = viewModel(
        factory = viewModelFactory { initializer { FirmwareViewModel(graph.firmwareRepository) } },
    )
    val unreadable = context.getString(R.string.firmware_unreadable)
    val notPbz = context.getString(R.string.firmware_not_pbz)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        viewModel.offerFrom({ graph.pbwFiles.copyToCache(uri) }, unreadable, notPbz)
    }
    LaunchedEffect(pendingPbz) {
        val uri = pendingPbz ?: return@LaunchedEffect
        viewModel.offerFrom({ graph.pbwFiles.copyToCache(uri) }, unreadable, notPbz)
        onPbzConsumed()
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    FirmwareScreen(
        state = state,
        onBack = onBack,
        onPickFile = { picker.launch(arrayOf("*/*")) },
        onConfirm = viewModel::confirmInstall,
        onCancel = viewModel::cancel,
        onMessageShown = viewModel::messageShown,
    )
}

@Composable
private fun CalendarEntry(graph: AppGraph, onBack: () -> Unit) {
    val viewModel: CalendarViewModel = viewModel(
        factory = viewModelFactory { initializer { CalendarViewModel(graph.calendarRepository) } },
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
        factory = viewModelFactory { initializer { NotificationAppsViewModel(graph.notificationSettings) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    NotificationAppsScreen(
        state = state,
        onBack = onBack,
        onQueryChange = viewModel::setQuery,
        onSendNotificationsChange = viewModel::setSendNotifications,
        onRespectDoNotDisturbChange = viewModel::setRespectDoNotDisturb,
        onSkipProgressChange = viewModel::setSkipProgress,
        onAppEnabledChange = viewModel::setAppEnabled,
        onAppClick = onAppClick,
        onShowSystemChange = viewModel::setShowSystem,
        onSortChange = viewModel::setSort,
    )
}

@Composable
private fun AppDetailEntry(graph: AppGraph, packageName: String, onBack: () -> Unit) {
    val viewModel: AppDetailViewModel = viewModel(
        key = packageName,
        factory = viewModelFactory { initializer { AppDetailViewModel(packageName, graph.notificationSettings) } },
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

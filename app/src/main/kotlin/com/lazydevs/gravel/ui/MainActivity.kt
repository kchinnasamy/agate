package com.lazydevs.gravel.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.Composable
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.lazydevs.gravel.ui.watches.ScreenshotSaver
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
import com.lazydevs.gravel.ui.navigation.HealthRoute
import com.lazydevs.gravel.ui.navigation.QuickRepliesRoute
import com.lazydevs.gravel.ui.navigation.ContactsRoute
import com.lazydevs.gravel.ui.navigation.VibePatternsRoute
import com.lazydevs.gravel.ui.navigation.NotificationOptionsRoute
import com.lazydevs.gravel.ui.navigation.CallsRoute
import com.lazydevs.gravel.ui.navigation.AppOptionsRoute
import com.lazydevs.gravel.ui.navigation.LanguageRoute
import com.lazydevs.gravel.ui.language.LanguageScreen
import com.lazydevs.gravel.ui.language.LanguageViewModel
import com.lazydevs.gravel.ui.apps.AppBackupViewModel
import com.lazydevs.gravel.ui.notificationapps.NotificationOptionsScreen
import com.lazydevs.gravel.ui.notificationapps.NotificationOptionsViewModel
import com.lazydevs.gravel.ui.calls.CallsScreen
import com.lazydevs.gravel.ui.calls.AppOptionsScreen
import com.lazydevs.gravel.ui.calls.PhoneSettingsViewModel
import com.lazydevs.gravel.ui.notificationapps.QuickRepliesScreen
import com.lazydevs.gravel.ui.notificationapps.QuickRepliesViewModel
import com.lazydevs.gravel.ui.contacts.ContactsScreen
import com.lazydevs.gravel.ui.contacts.ContactsViewModel
import com.lazydevs.gravel.ui.settings.VibePatternsScreen
import com.lazydevs.gravel.ui.settings.VibePatternsViewModel
import com.lazydevs.gravel.ui.health.HealthScreen
import com.lazydevs.gravel.ui.health.HealthViewModel
import com.lazydevs.gravel.ui.navigation.SearchRoute
import com.lazydevs.gravel.ui.search.SearchCatalogue
import com.lazydevs.gravel.ui.search.SearchScreen
import com.lazydevs.gravel.ui.search.SearchViewModel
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
import com.lazydevs.gravel.ui.notificationapps.MuteChoice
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
                val errors = remember { SnackbarHostState() }
                val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                val getLabel = stringResource(R.string.action_get)
                LaunchedEffect(Unit) {
                    appGraph.connection.errors.collect { e ->
                        val result = errors.showSnackbar(e.message, actionLabel = e.downloadUrl?.let { getLabel }, duration = SnackbarDuration.Long)
                        if (result == SnackbarResult.ActionPerformed) e.downloadUrl?.let { runCatching { uriHandler.openUri(it) } }
                    }
                }
                Box(Modifier.fillMaxSize()) {
                    GravelNavHost(appGraph, pendingPbw = pendingPbw, onPbwConsumed = { pendingPbw = null })
                    SnackbarHost(errors, Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
                }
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
                    onSearch = { backStack.add(SearchRoute) },
                    onManageWatches = { backStack.add(WatchesRoute) },
                    onOpenSettings = { backStack.add(WatchSettingsRoute) },
                    onOpenFirmware = { backStack.add(FirmwareRoute) },
                    onOpenHealth = { backStack.add(HealthRoute) },
                    onOpenCalls = { backStack.add(CallsRoute) },
                    onOpenAppOptions = { backStack.add(AppOptionsRoute) },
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
                    onOpenOptions = { backStack.add(NotificationOptionsRoute) },
                    onOpenContacts = { backStack.add(ContactsRoute) },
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
                WatchSettingsEntry(
                    graph, onBack = { backStack.removeLastOrNull() },
                    onOpenVibePatterns = { backStack.add(VibePatternsRoute) }, onOpenLanguage = { backStack.add(LanguageRoute) },
                )
            }
            entry<VibePatternsRoute> {
                val viewModel: VibePatternsViewModel = viewModel(
                    factory = viewModelFactory { initializer { VibePatternsViewModel(graph.watchSettingsRepository) } },
                )
                val patterns by viewModel.patterns.collectAsStateWithLifecycle()
                val context = LocalContext.current
                VibePatternsScreen(
                    patterns, onBack = { backStack.removeLastOrNull() }, onAdd = viewModel::add, onDelete = viewModel::delete,
                    onPreview = { timings -> previewVibration(context, timings) },
                )
            }
            entry<NotificationOptionsRoute> {
                val viewModel: NotificationOptionsViewModel = viewModel(
                    factory = viewModelFactory { initializer { NotificationOptionsViewModel(graph.notificationSettings) } },
                )
                val prefs by viewModel.prefs.collectAsStateWithLifecycle()
                NotificationOptionsScreen(
                    prefs, onBack = { backStack.removeLastOrNull() },
                    onMuteSounds = viewModel::setMuteSounds, onSendImages = viewModel::setSendImages,
                    onAndroidVibePatterns = viewModel::setAndroidVibePatterns, onNewAppsEnabled = viewModel::setNewAppsEnabled,
                    onOpenQuickReplies = { backStack.add(QuickRepliesRoute) },
                    onHideContentInLogs = viewModel::setHideContentInLogs,
                )
            }
            entry<CallsRoute> {
                val viewModel: PhoneSettingsViewModel = viewModel(
                    factory = viewModelFactory { initializer { PhoneSettingsViewModel(graph.phoneSettings) } },
                )
                val prefs by viewModel.prefs.collectAsStateWithLifecycle()
                CallsScreen(prefs, onBack = { backStack.removeLastOrNull() }, onEdit = viewModel::edit, onOpenContacts = { backStack.add(ContactsRoute) })
            }
            entry<AppOptionsRoute> {
                AppOptionsEntry(graph, onBack = { backStack.removeLastOrNull() })
            }
            entry<LanguageRoute> {
                LanguageEntry(graph, onBack = { backStack.removeLastOrNull() })
            }
            entry<QuickRepliesRoute> {
                val viewModel: QuickRepliesViewModel = viewModel(
                    factory = viewModelFactory { initializer { QuickRepliesViewModel(graph.notificationSettings) } },
                )
                val replies by viewModel.replies.collectAsStateWithLifecycle()
                QuickRepliesScreen(replies, onBack = { backStack.removeLastOrNull() }, onAdd = viewModel::add, onReplace = viewModel::replace, onRemove = viewModel::remove)
            }
            entry<ContactsRoute> {
                val viewModel: ContactsViewModel = viewModel(
                    factory = viewModelFactory { initializer { ContactsViewModel(graph.contactsRepository) } },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                ContactsScreen(state, onBack = { backStack.removeLastOrNull() }, onQueryChange = viewModel::setQuery, onOnlyNotifiedChange = viewModel::setOnlyNotified, onUpdate = viewModel::update)
            }
            entry<SearchRoute> {
                val context = LocalContext.current
                val catalogue = remember { SearchCatalogue.build(context) }
                val viewModel: SearchViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            SearchViewModel(
                                catalogue, graph.watchSettingsRepository, graph.notificationSettings,
                                watchSettingsPath = context.getString(R.string.tab_watch) + " › " + context.getString(R.string.watch_settings_title),
                                notificationsPath = context.getString(R.string.tab_phone) + " › " + context.getString(R.string.notification_apps_title),
                            )
                        }
                    },
                )
                val query by viewModel.query.collectAsStateWithLifecycle()
                val results by viewModel.results.collectAsStateWithLifecycle()
                SearchScreen(query, results, onQuery = viewModel::setQuery, onOpen = { backStack.add(it) }, onBack = { backStack.removeLastOrNull() })
            }
            entry<WeatherRoute> {
                val viewModel: WeatherViewModel = viewModel(
                    factory = viewModelFactory { initializer { WeatherViewModel(graph.weatherRepository) } },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                var backgroundGranted by remember { mutableStateOf(graph.weatherAccess.isBackgroundGranted) }
                val backgroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                    backgroundGranted = graph.weatherAccess.isBackgroundGranted
                    if (backgroundGranted) viewModel.refresh()
                }
                LifecycleResumeEffect(Unit) {
                    backgroundGranted = graph.weatherAccess.isBackgroundGranted
                    onPauseOrDispose { }
                }
                val search by viewModel.search.collectAsStateWithLifecycle()
                WeatherScreen(
                    state, onBack = { backStack.removeLastOrNull() }, onEnabledChange = viewModel::setEnabled, onRefresh = viewModel::refresh,
                    backgroundGranted = backgroundGranted,
                    onAllowBackground = { graph.weatherAccess.backgroundPermission?.let { backgroundLauncher.launch(it) } },
                    search = search,
                    onUseCurrentLocation = viewModel::setUseCurrentLocation, onRefreshMinutes = viewModel::setRefreshMinutes,
                    onRemovePlace = viewModel::removePlace, onSearchPlaces = viewModel::searchPlaces,
                    onAddPlace = viewModel::addPlace, onClearSearch = viewModel::clearSearch,
                    onAnswerBrokenApps = viewModel::setAnswerBrokenApps,
                )
            }
            entry<HealthRoute> {
                val viewModel: HealthViewModel = viewModel(
                    factory = viewModelFactory { initializer { HealthViewModel(graph.healthRepository) } },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                HealthScreen(state, onBack = { backStack.removeLastOrNull() }, onSync = viewModel::sync, onEdit = viewModel::edit, onRange = viewModel::setRange, onPrevious = viewModel::previous, onNext = viewModel::next)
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
    onOpenHealth: () -> Unit,
    onOpenCalls: () -> Unit,
    onOpenAppOptions: () -> Unit,
    onConfigure: (String, String) -> Unit,
    onOpenDeveloper: () -> Unit,
    onManageNotifications: () -> Unit,
    onManageCalendar: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenStore: () -> Unit,
    onSearch: () -> Unit = {},
) {
    val viewModel: HomeViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                HomeViewModel(
                    graph.connection, graph.notificationsStatus, graph.calendarAccess,
                    graph.voiceStatus, graph.companionLink, graph.callAccess,
                    graph.weatherAccess, graph.weatherRepository, graph.bluetoothAccess, graph.firmwareRepository,
                )
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        viewModel.onCalendarPermissionResult()
        activity?.openSettingsIfSuppressed(result.denied())
    }
    val weatherPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        viewModel.onWeatherPermissionResult()
        // Either location grant will do; only a full refusal needs Settings.
        if (result.values.none { it }) activity?.openSettingsIfSuppressed(result.denied())
    }
    val voicePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onVoicePermissionResult()
        if (!granted) activity?.openSettingsIfSuppressed(listOf(viewModel.voicePermission))
    }
    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        viewModel.onBluetoothPermissionResult()
        activity?.openSettingsIfSuppressed(result.denied())
    }
    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onBackgroundLocationResult()
        if (!granted) activity?.openSettingsIfSuppressed(listOfNotNull(viewModel.backgroundLocationPermission))
    }
    val callPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        viewModel.onCallPermissionResult()
        activity?.openSettingsIfSuppressed(result.denied())
    }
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
        onOpenHealth = onOpenHealth,
        onOpenDeveloper = onOpenDeveloper,
        onOpenSource = { uriHandler.openUri(SOURCE_URL) },
        appsTab = {
            val appsViewModel = rememberAppsViewModel(graph)
            val appsState by appsViewModel.state.collectAsStateWithLifecycle()
            AppsContent(
                state = appsState, onLaunch = appsViewModel::launch, onRemove = appsViewModel::remove,
                onConfigure = onConfigure, onMessageShown = appsViewModel::messageShown, onOpenStore = onOpenStore,
                onOpenOptions = onOpenAppOptions, onMove = appsViewModel::move,
                onConfirmReview = appsViewModel::confirmReview, onCancelReview = appsViewModel::cancelReview,
                onCheckUpdates = appsViewModel::checkForUpdates, onUpdate = appsViewModel::update,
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
        onOpenCalls = onOpenCalls,
        onGrantBluetooth = { bluetoothPermissionLauncher.launch(viewModel.bluetoothPermissions.toTypedArray()) },
        onGrantWeatherBackground = { viewModel.backgroundLocationPermission?.let { backgroundLocationLauncher.launch(it) } },
        onSearch = onSearch,
        onLinkCompanion = viewModel::linkCompanion,
    )
}

@Composable
private fun rememberAppsViewModel(graph: AppGraph): AppsViewModel {
    val context = LocalContext.current
    return viewModel(
        factory = viewModelFactory {
            initializer {
                AppsViewModel(
                    repository = graph.lockerRepository,
                    store = graph.storeRepository,
                    strings = AppsViewModel.Strings(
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

private fun Map<String, Boolean>.denied(): List<String> = filterValues { !it }.keys.toList()

/**
 * After the second refusal Android stops showing the dialog and reports a denial straight away;
 * the only way left to grant is the app's Settings page, so take the user there.
 */
private fun Activity.openSettingsIfSuppressed(denied: List<String>) {
    if (denied.isNotEmpty() && denied.none { shouldShowRequestPermissionRationale(it) }) openAppSettings(this)
}

private fun openAppSettings(context: android.content.Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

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
        viewModel.installFrom { graph.pbwFiles.copyToCache(uri)?.let { kotlinx.io.files.Path(it.absolutePath) } }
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
    val context = LocalContext.current
    val viewModel: WatchesViewModel = viewModel(
        factory = viewModelFactory { initializer { WatchesViewModel(graph.connection, ScreenshotSaver(context.applicationContext)::save, graph.companionLink) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val linkLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { viewModel.onLinkDialogClosed() }
    LaunchedEffect(viewModel) {
        viewModel.linkRequests.collect { linkLauncher.launch(IntentSenderRequest.Builder(it).build()) }
    }
    WatchesScreen(
        state = state,
        onBack = onBack,
        onToggleScan = viewModel::toggleScan,
        onConnect = viewModel::connect,
        onDisconnect = viewModel::disconnect,
        onForget = viewModel::forget,
        onPair = viewModel::pair,
        onRename = viewModel::rename,
        onScreenshot = viewModel::screenshot,
        messages = viewModel.messages,
        onSettings = onSettings,
        onFirmware = onFirmware,
    )
}

@Composable
private fun WatchSettingsEntry(graph: AppGraph, onBack: () -> Unit, onOpenVibePatterns: () -> Unit, onOpenLanguage: () -> Unit) {
    val viewModel: WatchSettingsViewModel = viewModel(
        factory = viewModelFactory { initializer { WatchSettingsViewModel(graph.watchSettingsRepository, graph.alertPrefs) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    WatchSettingsScreen(
        state = state, onBack = onBack,
        onToggle = viewModel::setToggle, onChoice = viewModel::setChoice, onNumber = viewModel::setNumber,
        onColor = viewModel::setColor, onNotificationVibe = viewModel::setNotificationVibe, onCalendarVibe = viewModel::setCalendarVibe,
        onOpenVibePatterns = onOpenVibePatterns,
        onOpenLanguage = onOpenLanguage,
        onShortcut = viewModel::setShortcut, onSchedule = viewModel::setSchedule, onReset = viewModel::resetToDefaults,
        onNotifyFullCharge = viewModel::setNotifyFullCharge,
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
        viewModel.offerFrom({ graph.pbwFiles.copyToCache(uri)?.let { kotlinx.io.files.Path(it.absolutePath) } }, unreadable, notPbz)
    }
    LaunchedEffect(pendingPbz) {
        val uri = pendingPbz ?: return@LaunchedEffect
        viewModel.offerFrom({ graph.pbwFiles.copyToCache(uri)?.let { kotlinx.io.files.Path(it.absolutePath) } }, unreadable, notPbz)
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
        onCheckForUpdate = viewModel::checkForUpdate,
        onInstallUpdate = viewModel::requestUpdate,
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
        onPinsChange = viewModel::setPins,
        onShowDeclinedChange = viewModel::setShowDeclined,
        onPinColorsChange = viewModel::setPinColors,
    )
}

@Composable
private fun NotificationAppsEntry(
    graph: AppGraph, onBack: () -> Unit, onAppClick: (String) -> Unit,
    onOpenOptions: () -> Unit, onOpenContacts: () -> Unit,
) {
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
        onOpenOptions = onOpenOptions,
        onOpenContacts = onOpenContacts,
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
        onAddRule = viewModel::addRule,
        onDeleteRule = viewModel::deleteRule,
        onMute = { viewModel.setMute(it) },
        onVibePattern = viewModel::setVibePattern, onIcon = viewModel::setIcon, onColor = viewModel::setColor,
    )
}

/** Plays a watch vibration pattern on the phone so the user can judge it before saving. */
private fun previewVibration(context: android.content.Context, timings: List<Long>) {
    val vibrator = context.getSystemService(android.os.Vibrator::class.java) ?: return
    // Waveform timings start with an "off" slot; the pattern itself starts with "on".
    val waveform = LongArray(timings.size + 1).also { timings.forEachIndexed { i, t -> it[i + 1] = t } }
    vibrator.vibrate(android.os.VibrationEffect.createWaveform(waveform, -1))
}

@Composable
private fun AppOptionsEntry(graph: AppGraph, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel: PhoneSettingsViewModel = viewModel(
        factory = viewModelFactory { initializer { PhoneSettingsViewModel(graph.phoneSettings) } },
    )
    val backup: AppBackupViewModel = viewModel(
        factory = viewModelFactory { initializer { AppBackupViewModel(graph.lockerRepository, graph.storeRepository) } },
    )
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val restore by backup.restore.collectAsStateWithLifecycle()
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val json = backup.exportJson()
            val ok = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) } != null }.getOrDefault(false)
            }
            Toast.makeText(context, if (ok) R.string.backup_exported else R.string.backup_export_failed, Toast.LENGTH_SHORT).show()
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val json = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()
            }
            backup.restore(json ?: "")
        }
    }
    val fileName = context.getString(R.string.backup_file_name)
    AppOptionsScreen(
        prefs, onBack = onBack, onEdit = viewModel::edit, restore = restore,
        onExport = { exporter.launch(fileName) },
        onRestore = { importer.launch(arrayOf("application/json", "text/plain", "*/*")) },
    )
}

@Composable
private fun LanguageEntry(graph: AppGraph, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel: LanguageViewModel = viewModel(
        factory = viewModelFactory { initializer { LanguageViewModel(graph.languageRepository) } },
    )
    LaunchedEffect(viewModel) { viewModel.observe() }
    val unreadable = context.getString(R.string.firmware_unreadable)
    val notPbl = context.getString(R.string.language_not_pbl)
    val failed = context.getString(R.string.language_change_failed)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch { viewModel.install(graph.pbwFiles.copyToCache(uri)?.let { kotlinx.io.files.Path(it.absolutePath) }, unreadable, notPbl) }
    }
    val ui by viewModel.state.collectAsStateWithLifecycle()
    LanguageScreen(
        ui, onBack = onBack,
        onActivate = { viewModel.activate(it, failed) },
        onRemove = { viewModel.remove(it, failed) },
        onPickFile = { picker.launch(arrayOf("*/*")) },
    )
}

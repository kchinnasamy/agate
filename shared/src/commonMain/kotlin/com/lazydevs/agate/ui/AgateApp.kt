package com.lazydevs.agate.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.lazydevs.agate.res.*
import com.lazydevs.agate.ui.apps.*
import com.lazydevs.agate.ui.calendar.*
import com.lazydevs.agate.ui.calls.*
import com.lazydevs.agate.ui.contacts.*
import com.lazydevs.agate.ui.developer.*
import com.lazydevs.agate.ui.firmware.*
import com.lazydevs.agate.ui.health.*
import com.lazydevs.agate.ui.home.*
import com.lazydevs.agate.ui.language.*
import com.lazydevs.agate.ui.navigation.*
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import com.lazydevs.agate.ui.whatsnew.WhatsNewDialog
import com.lazydevs.agate.battery.BatterySummary
import com.lazydevs.agate.ui.battery.BatteryScreen
import com.lazydevs.agate.ui.activity.AppActivityScreen
import com.lazydevs.agate.ui.activity.PermissionUseScreen
import com.lazydevs.agate.ui.activity.DataUsageScreen
import com.lazydevs.agate.ui.notificationapps.RecentNotificationsScreen
import com.lazydevs.agate.ui.plugins.BuiltInPluginsScreen
import com.lazydevs.agate.ui.voice.DictationScreen
import kotlin.time.Clock
import com.lazydevs.agate.ui.notificationapps.*
import com.lazydevs.agate.ui.search.*
import com.lazydevs.agate.ui.settings.*
import com.lazydevs.agate.ui.store.*
import com.lazydevs.agate.ui.config.*
import com.lazydevs.agate.ui.watches.*
import com.lazydevs.agate.ui.weather.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private const val SOURCE_URL = "https://github.com/kchinnasamy/agate"

/**
 * The whole app: navigation between screens, plus the library's user-facing errors as a snackbar.
 * [openedFile] is a file another app handed over; [onOpenedFileConsumed] clears it once taken.
 */
@Composable
fun AgateApp(graph: AgateGraph, platform: AgatePlatform, openedFile: OpenedFile? = null, onOpenedFileConsumed: () -> Unit = {}) {
    val errors = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current
    val getLabel = stringResource(Res.string.action_get)
    LaunchedEffect(Unit) {
        graph.connection.errors.collect { e ->
            val result = errors.showSnackbar(e.message, actionLabel = e.downloadUrl?.let { getLabel }, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) e.downloadUrl?.let { runCatching { uriHandler.openUri(it) } }
        }
    }
    LaunchedEffect(Unit) { platform.messages.collect { errors.showSnackbar(it) } }
    Box(Modifier.fillMaxSize()) {
        AgateNavHost(graph, platform, openedFile, onOpenedFileConsumed)
        SnackbarHost(errors, Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
    }
}

/** Navigation 3: a back stack of route keys; each entry gets its own ViewModel store. */
@Composable
private fun AgateNavHost(graph: AgateGraph, platform: AgatePlatform, openedFile: OpenedFile?, onOpenedFileConsumed: () -> Unit) {
    val backStack = rememberAgateBackStack(HomeRoute)
    val back: () -> Unit = { backStack.removeLastOrNull() }
    // A shared .pbw opens the Apps screen, a .pbz the Firmware screen; each performs the install.
    LaunchedEffect(openedFile) {
        val file = openedFile ?: return@LaunchedEffect
        val target = if (file.isFirmware) FirmwareRoute else AppsRoute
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
                    graph, platform,
                    onSearch = { backStack.add(SearchRoute) },
                    onManageWatches = { backStack.add(WatchesRoute) },
                    onOpenSettings = { backStack.add(WatchSettingsRoute) },
                    onOpenFirmware = { backStack.add(FirmwareRoute) },
                    onOpenHealth = { backStack.add(HealthRoute) },
                    onOpenBattery = { backStack.add(BatteryRoute) },
                    onOpenActivity = { backStack.add(AppActivityRoute) },
                    onOpenPermissionUse = { backStack.add(PermissionUseRoute) },
                    onOpenDataUsage = { backStack.add(DataUsageRoute) },
                    onOpenBuiltInPlugins = { backStack.add(BuiltInPluginsRoute) },
                    onOpenDictation = { backStack.add(DictationRoute) },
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
                    onBack = back,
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
                StoreCollectionScreen(route.title, state, onBack = back, onLoadMore = viewModel::loadMore, onOpenApp = { backStack.add(StoreAppRoute(it)) })
            }
            entry<StoreAppRoute> { route ->
                val viewModel: StoreAppViewModel = viewModel(
                    key = route.id,
                    factory = viewModelFactory { initializer { StoreAppViewModel(graph.storeRepository, graph.lockerRepository, route.id) } },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                StoreAppScreen(state, onBack = back, onInstall = viewModel::install, onMessageShown = viewModel::messageShown, onAnswerReview = viewModel::answerReview)
            }
            entry<NotificationAppsRoute> {
                NotificationAppsEntry(
                    graph,
                    onBack = back,
                    onAppClick = { backStack.add(NotificationAppDetailRoute(it)) },
                    onOpenOptions = { backStack.add(NotificationOptionsRoute) },
                    onOpenContacts = { backStack += ContactsRoute }.takeIf { graph.contactsRepository.isSupported },
                    onOpenRecent = { backStack.add(RecentNotificationsRoute) },
                )
            }
            entry<DictationRoute> {
                val recognizers = graph.speechRecognizers
                val chosen by recognizers.chosen.collectAsStateWithLifecycle()
                // Read on each visit: an app installed or removed meanwhile shows up.
                val installed = remember { recognizers.installed() }
                val rebbleState by graph.rebbleVoice.state.collectAsStateWithLifecycle()
                val whisperStates = graph.whisperModels?.states?.collectAsStateWithLifecycle()?.value
                val notAModel = stringResource(Res.string.dictation_whisper_import_bad)
                val importModel = platform.rememberFilePicker { picked ->
                    if (picked != null && graph.whisperModels?.import(picked) == false) platform.showMessage(notAModel)
                }
                val done = stringResource(Res.string.dictation_rebble_done)
                val doneNoVoice = stringResource(Res.string.dictation_rebble_done_no_voice)
                val badLink = stringResource(Res.string.dictation_rebble_bad_link)
                val failed = stringResource(Res.string.dictation_rebble_failed)
                DictationScreen(
                    recognizers.defaultName, installed, chosen, onChoose = recognizers::choose, onBack = back,
                    rebble = rebbleState,
                    onRebbleSignIn = platform::openRebbleSignIn,
                    onRebblePaste = { link ->
                        when (val result = graph.rebbleVoice.signIn(link)) {
                            is com.lazydevs.agate.voice.rebble.RebbleVoice.SignInResult.Done -> if (result.hasVoice) done else doneNoVoice
                            com.lazydevs.agate.voice.rebble.RebbleVoice.SignInResult.NotASignInLink -> badLink
                            is com.lazydevs.agate.voice.rebble.RebbleVoice.SignInResult.Failed -> failed
                        }
                    },
                    onRebbleSignOut = {
                        graph.rebbleVoice.signOut()
                        if (chosen == com.lazydevs.agate.voice.SpeechRecognizers.REBBLE) recognizers.choose(null)
                    },
                    models = whisperStates,
                    onDownloadModel = { graph.whisperModels?.download(it) },
                    onCancelModel = { graph.whisperModels?.cancel(it) },
                    onDeleteModel = { id ->
                        graph.whisperModels?.delete(id)
                        if (chosen == com.lazydevs.agate.voice.whisper.WhisperModels.choiceId(id)) recognizers.choose(null)
                    },
                    onImportModel = importModel,
                    importedBytes = whisperStates?.let { graph.whisperModels?.importedBytes() },
                )
            }
            entry<BuiltInPluginsRoute> {
                val plugins by remember { graph.builtInPlugins.plugins }.collectAsStateWithLifecycle(null)
                BuiltInPluginsScreen(plugins, onEnabledChange = graph.builtInPlugins::setEnabled, onBack = back)
            }
            entry<RecentNotificationsRoute> {
                val recent by remember { graph.notificationSettings.recentAll() }.collectAsStateWithLifecycle(null)
                val names by remember { graph.notificationSettings.apps.map { apps -> apps.associate { it.packageName to it.name } } }
                    .collectAsStateWithLifecycle(emptyMap())
                RecentNotificationsScreen(recent, names, onBack = back, onAppClick = { backStack.add(NotificationAppDetailRoute(it)) })
            }
            entry<NotificationAppDetailRoute> { route -> AppDetailEntry(graph, route.packageName, onBack = back) }
            entry<CalendarRoute> { CalendarEntry(graph, onBack = back) }
            entry<WatchesRoute> {
                WatchesEntry(graph, platform, onBack = back, onSettings = { backStack.add(WatchSettingsRoute) }, onFirmware = { backStack.add(FirmwareRoute) })
            }
            entry<AppsRoute> {
                AppsEntry(graph, openedFile?.takeIf { !it.isFirmware }, onOpenedFileConsumed, onBack = back, onConfigure = { id, title -> backStack.add(ConfigRoute(id, title)) })
            }
            entry<ConfigRoute> { route ->
                val viewModel: ConfigViewModel = viewModel(
                    key = route.appId,
                    factory = viewModelFactory { initializer { ConfigViewModel(route.appId, graph.lockerRepository, route.title) } },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                ConfigScreen(title = route.title, state = state, bridge = viewModel.bridge, onBack = back, onPageClosed = viewModel::pageClosed)
            }
            entry<DeveloperRoute> {
                val viewModel: DeveloperViewModel = viewModel(
                    factory = viewModelFactory { initializer { DeveloperViewModel(graph.developerRepository) { platform.shareLogs() } } },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                DeveloperScreen(state = state, onBack = back, onDevConnectionChange = viewModel::setDevConnection, onExportLogs = viewModel::exportLogs)
            }
            entry<WatchSettingsRoute> {
                WatchSettingsEntry(graph, onBack = back, onOpenVibePatterns = { backStack.add(VibePatternsRoute) }, onOpenLanguage = { backStack.add(LanguageRoute) })
            }
            entry<VibePatternsRoute> {
                val viewModel: VibePatternsViewModel = viewModel(
                    factory = viewModelFactory { initializer { VibePatternsViewModel(graph.watchSettingsRepository) } },
                )
                val patterns by viewModel.patterns.collectAsStateWithLifecycle()
                VibePatternsScreen(
                    patterns, onBack = back, onAdd = viewModel::add, onDelete = viewModel::delete,
                    onPreview = if (platform.canPreviewVibration) platform::previewVibration else null,
                )
            }
            entry<NotificationOptionsRoute> {
                val viewModel: NotificationOptionsViewModel = viewModel(
                    factory = viewModelFactory { initializer { NotificationOptionsViewModel(graph.notificationSettings) } },
                )
                val prefs by viewModel.prefs.collectAsStateWithLifecycle()
                val reads = graph.notificationsStatus.readsPhoneNotifications
                NotificationOptionsScreen(
                    prefs, onBack = back,
                    onMuteSounds = viewModel::setMuteSounds.takeIf { reads }, onSendImages = viewModel::setSendImages.takeIf { reads },
                    onAndroidVibePatterns = viewModel::setAndroidVibePatterns.takeIf { reads }, onNewAppsEnabled = viewModel::setNewAppsEnabled,
                    onOpenQuickReplies = { backStack.add(QuickRepliesRoute) },
                    onHideContentInLogs = viewModel::setHideContentInLogs,
                )
            }
            entry<CallsRoute> {
                val viewModel: PhoneSettingsViewModel = viewModel(
                    factory = viewModelFactory { initializer { PhoneSettingsViewModel(graph.phoneSettings) } },
                )
                val prefs by viewModel.prefs.collectAsStateWithLifecycle()
                CallsScreen(prefs, onBack = back, onEdit = viewModel::edit, onOpenContacts = { backStack += ContactsRoute }.takeIf { graph.contactsRepository.isSupported })
            }
            entry<AppOptionsRoute> { AppOptionsEntry(graph, platform, onBack = back) }
            entry<LanguageRoute> { LanguageEntry(graph, platform, onBack = back) }
            entry<QuickRepliesRoute> {
                val viewModel: QuickRepliesViewModel = viewModel(
                    factory = viewModelFactory { initializer { QuickRepliesViewModel(graph.notificationSettings) } },
                )
                val replies by viewModel.replies.collectAsStateWithLifecycle()
                QuickRepliesScreen(replies, onBack = back, onAdd = viewModel::add, onReplace = viewModel::replace, onRemove = viewModel::remove)
            }
            entry<ContactsRoute> {
                val viewModel: ContactsViewModel = viewModel(
                    factory = viewModelFactory { initializer { ContactsViewModel(graph.contactsRepository) } },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                ContactsScreen(state, onBack = back, onQueryChange = viewModel::setQuery, onOnlyNotifiedChange = viewModel::setOnlyNotified, onUpdate = viewModel::update)
            }
            entry<SearchRoute> {
                val viewModel: SearchViewModel = viewModel(
                    factory = viewModelFactory { initializer { SearchViewModel(graph.watchSettingsRepository, graph.notificationSettings) } },
                )
                val query by viewModel.query.collectAsStateWithLifecycle()
                val results by viewModel.results.collectAsStateWithLifecycle()
                SearchScreen(query, results, onQuery = viewModel::setQuery, onOpen = { backStack.add(it) }, onBack = back)
            }
            entry<WeatherRoute> {
                val viewModel: WeatherViewModel = viewModel(
                    factory = viewModelFactory { initializer { WeatherViewModel(graph.weatherRepository) } },
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                var backgroundGranted by remember { mutableStateOf(graph.weatherAccess.isBackgroundGranted) }
                val backgroundRequest = platform.rememberPermissionRequest {
                    backgroundGranted = graph.weatherAccess.isBackgroundGranted
                    if (backgroundGranted) viewModel.refresh()
                }
                LifecycleResumeEffect(Unit) {
                    backgroundGranted = graph.weatherAccess.isBackgroundGranted
                    onPauseOrDispose { }
                }
                val search by viewModel.search.collectAsStateWithLifecycle()
                WeatherScreen(
                    state, onBack = back, onEnabledChange = viewModel::setEnabled, onRefresh = viewModel::refresh,
                    backgroundGranted = backgroundGranted,
                    onAllowBackground = { graph.weatherAccess.backgroundPermission?.let { backgroundRequest(listOf(it)) } },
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
                HealthScreen(state, onBack = back, onSync = viewModel::sync, onEdit = viewModel::edit, onRange = viewModel::setRange, onPrevious = viewModel::previous, onNext = viewModel::next, onOpenDay = { viewModel.openDay(it) })
            }
            entry<AppActivityRoute> {
                val entries by remember { graph.appActivityRepository.activity }.collectAsStateWithLifecycle(null)
                AppActivityScreen(entries, graph.appActivityRepository.keptDays, onBack = back)
            }
            entry<DataUsageRoute> {
                val usage by remember { graph.appActivityRepository.dataUsage }.collectAsStateWithLifecycle(null)
                DataUsageScreen(usage, graph.appActivityRepository.dataUsageDays, onBack = back)
            }
            entry<PermissionUseRoute> {
                val uses by remember { graph.appActivityRepository.permissionUse }.collectAsStateWithLifecycle(null)
                val scope = rememberCoroutineScope()
                PermissionUseScreen(
                    uses,
                    permissionsOf = graph.lockerRepository::permissions,
                    onSetPermission = { id, key, allow -> scope.launch { graph.lockerRepository.decidePermissions(id, mapOf(key to allow)) } },
                    onBack = back,
                )
            }
            entry<BatteryRoute> {
                val heartbeats by graph.batteryHistory.heartbeats.collectAsStateWithLifecycle()
                BatteryScreen(remember(heartbeats) { BatterySummary.of(heartbeats, Clock.System.now()) }, onBack = back)
            }
            entry<FirmwareRoute> {
                FirmwareEntry(graph, platform, openedFile?.takeIf { it.isFirmware }, onOpenedFileConsumed, onBack = back)
            }
        },
    )
}

@Composable
private fun HomeEntry(
    graph: AgateGraph,
    platform: AgatePlatform,
    onManageWatches: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFirmware: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenPermissionUse: () -> Unit,
    onOpenDataUsage: () -> Unit,
    onOpenBuiltInPlugins: () -> Unit,
    onOpenDictation: () -> Unit,
    onOpenCalls: () -> Unit,
    onOpenAppOptions: () -> Unit,
    onConfigure: (String, String) -> Unit,
    onOpenDeveloper: () -> Unit,
    onManageNotifications: () -> Unit,
    onManageCalendar: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenStore: () -> Unit,
    onSearch: () -> Unit,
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
    val requestCalendar = platform.rememberPermissionRequest { viewModel.onCalendarPermissionResult() }
    // Either location grant will do; only a full refusal needs Settings.
    val requestWeather = platform.rememberPermissionRequest(anyGrantSuffices = true) { viewModel.onWeatherPermissionResult() }
    val requestVoice = platform.rememberPermissionRequest { viewModel.onVoicePermissionResult() }
    val requestBluetooth = platform.rememberPermissionRequest { viewModel.onBluetoothPermissionResult() }
    val requestBackgroundLocation = platform.rememberPermissionRequest { viewModel.onBackgroundLocationResult() }
    val requestCalls = platform.rememberPermissionRequest { viewModel.onCallPermissionResult() }
    val showLinkDialog = platform.rememberSystemDialog { viewModel.onCompanionLinkResult() }
    LaunchedEffect(viewModel) { viewModel.linkRequests.collect { showLinkDialog(it) } }

    // Grants change in Settings / system dialogs; re-read each time we come back.
    LifecycleResumeEffect(Unit) {
        viewModel.refreshGrants()
        onPauseOrDispose { }
    }

    // Release notes once after an update. A known watch means Agate was in use before, which tells
    // an update from a fresh install when no version was recorded yet.
    LaunchedEffect(Unit) { graph.whatsNew.check(usedBefore = graph.connection.watches.first().isNotEmpty()) }
    val unseenNotes by graph.whatsNew.unseen.collectAsStateWithLifecycle()
    var showAllNotes by rememberSaveable { mutableStateOf(false) }
    when {
        unseenNotes.isNotEmpty() -> WhatsNewDialog(unseenNotes, onDismiss = graph.whatsNew::dismiss)
        showAllNotes -> WhatsNewDialog(graph.whatsNew.all, onDismiss = { showAllNotes = false })
    }

    val uriHandler = LocalUriHandler.current
    HomeScreen(
        version = platform.version,
        onOpenWhatsNew = { showAllNotes = true },
        developerConnection = graph.developerRepository.isSupported,
        state = state,
        onManageWatches = onManageWatches,
        onOpenSettings = onOpenSettings,
        onOpenFirmware = onOpenFirmware,
        onOpenHealth = onOpenHealth,
        onOpenBattery = onOpenBattery,
        onOpenDeveloper = onOpenDeveloper,
        onOpenSource = { uriHandler.openUri(SOURCE_URL) },
        appsTab = {
            val appsViewModel = rememberAppsViewModel(graph)
            val appsState by appsViewModel.state.collectAsStateWithLifecycle()
            AppsContent(
                state = appsState, onLaunch = appsViewModel::launch, onRemove = appsViewModel::remove,
                onConfigure = onConfigure, onMessageShown = appsViewModel::messageShown, onOpenStore = onOpenStore,
                onOpenOptions = onOpenAppOptions, onMove = appsViewModel::move,
                onOpenActivity = onOpenActivity, onOpenPermissionUse = onOpenPermissionUse, onOpenDataUsage = onOpenDataUsage, onOpenBuiltInPlugins = onOpenBuiltInPlugins,
                onConfirmReview = appsViewModel::confirmReview, onCancelReview = appsViewModel::cancelReview,
                onAnswerPermissions = appsViewModel::answerPermissions,
                onCheckUpdates = appsViewModel::checkForUpdates, onUpdate = appsViewModel::update,
                permissionsOf = appsViewModel::permissions, onSetPermission = appsViewModel::setPermission,
            )
        },
        onGrantNotifications = viewModel::requestNotificationAccess,
        onManageNotifications = onManageNotifications,
        onSendTestNotification = viewModel::sendTestNotification,
        onGrantCalendar = { requestCalendar(viewModel.calendarPermissions) },
        onManageCalendar = onManageCalendar,
        onEnableDictation = { requestVoice(listOf(viewModel.voicePermission)) },
        onOpenDictation = onOpenDictation,
        onGrantCalls = { requestCalls(viewModel.callPermissions) },
        onGrantWeather = { requestWeather(viewModel.weatherPermissions) },
        onOpenWeather = onOpenWeather,
        onOpenCalls = onOpenCalls,
        onGrantBluetooth = { requestBluetooth(viewModel.bluetoothPermissions) },
        onGrantWeatherBackground = { viewModel.backgroundLocationPermission?.let { requestBackgroundLocation(listOf(it)) } },
        onSearch = onSearch,
        onLinkCompanion = viewModel::linkCompanion,
    )
}

@Composable
private fun rememberAppsViewModel(graph: AgateGraph): AppsViewModel = viewModel(
    factory = viewModelFactory {
        initializer { AppsViewModel(repository = graph.lockerRepository, store = graph.storeRepository, strings = AppsViewModel.Strings.Default) }
    },
)

@Composable
private fun AppsEntry(graph: AgateGraph, opened: OpenedFile?, onOpenedFileConsumed: () -> Unit, onBack: () -> Unit, onConfigure: (String, String) -> Unit) {
    val viewModel = rememberAppsViewModel(graph)
    LaunchedEffect(opened) {
        val file = opened ?: return@LaunchedEffect
        // Hand the work to the view model before clearing the trigger: clearing recomposes and
        // cancels this effect, which must not take the install down with it.
        viewModel.installFrom { file.load() }
        onOpenedFileConsumed()
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    AppsScreen(
        state = state,
        onBack = onBack,
        onLaunch = viewModel::launch,
        onRemove = viewModel::remove,
        onConfigure = onConfigure,
        onMessageShown = viewModel::messageShown,
        onConfirmReview = viewModel::confirmReview,
        onCancelReview = viewModel::cancelReview,
        onAnswerPermissions = viewModel::answerPermissions,
        permissionsOf = viewModel::permissions,
        onSetPermission = viewModel::setPermission,
    )
}

@Composable
private fun WatchesEntry(graph: AgateGraph, platform: AgatePlatform, onBack: () -> Unit, onSettings: () -> Unit, onFirmware: () -> Unit) {
    val viewModel: WatchesViewModel = viewModel(
        factory = viewModelFactory { initializer { WatchesViewModel(graph.connection, platform::saveScreenshot, graph.companionLink) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val showLinkDialog = platform.rememberSystemDialog { viewModel.onLinkDialogClosed() }
    LaunchedEffect(viewModel) { viewModel.linkRequests.collect { showLinkDialog(it) } }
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
        onOpenBluetoothSettings = platform::openBluetoothSettings,
    )
}

@Composable
private fun WatchSettingsEntry(graph: AgateGraph, onBack: () -> Unit, onOpenVibePatterns: () -> Unit, onOpenLanguage: () -> Unit) {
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
private fun FirmwareEntry(graph: AgateGraph, platform: AgatePlatform, opened: OpenedFile?, onOpenedFileConsumed: () -> Unit, onBack: () -> Unit) {
    val viewModel: FirmwareViewModel = viewModel(
        factory = viewModelFactory { initializer { FirmwareViewModel(graph.firmwareRepository) } },
    )
    val unreadable = stringResource(Res.string.firmware_unreadable)
    val notPbz = stringResource(Res.string.firmware_not_pbz)
    val pick = platform.rememberFilePicker { path -> viewModel.offerFrom({ path }, unreadable, notPbz) }
    LaunchedEffect(opened) {
        val file = opened ?: return@LaunchedEffect
        viewModel.offerFrom({ file.load() }, unreadable, notPbz)
        onOpenedFileConsumed()
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    FirmwareScreen(
        state = state,
        onBack = onBack,
        onPickFile = pick,
        onConfirm = viewModel::confirmInstall,
        onCancel = viewModel::cancel,
        onMessageShown = viewModel::messageShown,
        onCheckForUpdate = viewModel::checkForUpdate,
        onInstallUpdate = viewModel::requestUpdate,
    )
}

@Composable
private fun CalendarEntry(graph: AgateGraph, onBack: () -> Unit) {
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
private fun NotificationAppsEntry(graph: AgateGraph, onBack: () -> Unit, onAppClick: (String) -> Unit, onOpenOptions: () -> Unit, onOpenContacts: (() -> Unit)?, onOpenRecent: () -> Unit) {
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
        onOpenRecent = onOpenRecent,
    )
}

@Composable
private fun AppDetailEntry(graph: AgateGraph, packageName: String, onBack: () -> Unit) {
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

@Composable
private fun AppOptionsEntry(graph: AgateGraph, platform: AgatePlatform, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val viewModel: PhoneSettingsViewModel = viewModel(
        factory = viewModelFactory { initializer { PhoneSettingsViewModel(graph.phoneSettings) } },
    )
    val backup: AppBackupViewModel = viewModel(
        factory = viewModelFactory { initializer { AppBackupViewModel(graph.lockerRepository, graph.storeRepository) } },
    )
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val restore by backup.restore.collectAsStateWithLifecycle()
    val export = platform.rememberTextExport { ok ->
        scope.launch { platform.showMessage(getString(if (ok) Res.string.backup_exported else Res.string.backup_export_failed)) }
    }
    val import = platform.rememberTextImport { json -> backup.restore(json ?: "") }
    val fileName = stringResource(Res.string.backup_file_name)
    AppOptionsScreen(
        prefs, onBack = onBack, onEdit = viewModel::edit, restore = restore,
        onExport = { scope.launch { export(fileName, backup.exportJson()) } },
        onRestore = import,
    )
}

@Composable
private fun LanguageEntry(graph: AgateGraph, platform: AgatePlatform, onBack: () -> Unit) {
    val viewModel: LanguageViewModel = viewModel(
        factory = viewModelFactory { initializer { LanguageViewModel(graph.languageRepository) } },
    )
    LaunchedEffect(viewModel) { viewModel.observe() }
    val unreadable = stringResource(Res.string.firmware_unreadable)
    val notPbl = stringResource(Res.string.language_not_pbl)
    val failed = stringResource(Res.string.language_change_failed)
    val pick = platform.rememberFilePicker { path -> viewModel.install(path, unreadable, notPbl) }
    val ui by viewModel.state.collectAsStateWithLifecycle()
    LanguageScreen(
        ui, onBack = onBack,
        onActivate = { viewModel.activate(it, failed) },
        onRemove = { viewModel.remove(it, failed) },
        onPickFile = pick,
    )
}

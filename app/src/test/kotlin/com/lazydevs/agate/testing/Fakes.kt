package com.lazydevs.agate.testing

import android.content.IntentSender
import com.lazydevs.agate.calendar.CalendarAccess
import com.lazydevs.agate.calendar.CalendarRepository
import com.lazydevs.agate.calendar.CalendarRow
import com.lazydevs.agate.calls.CallAccess
import com.lazydevs.agate.companion.CompanionLink
import com.lazydevs.agate.core.WatchRepository
import com.lazydevs.agate.core.WatchSummary
import com.lazydevs.agate.notifications.AppChannels
import com.lazydevs.agate.notifications.AppRow
import com.lazydevs.agate.notifications.NotificationPrefs
import com.lazydevs.agate.notifications.NotificationSettings
import com.lazydevs.agate.notifications.NotificationsStatus
import com.lazydevs.agate.voice.VoiceStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

class FakeWatchRepository : WatchRepository {
    val list = MutableStateFlow<List<WatchSummary>>(emptyList())
    override val watches: Flow<List<WatchSummary>> = list
    override val isScanning = MutableStateFlow(false)
    override val bluetoothOn = MutableStateFlow(true)
    val calls = mutableListOf<String>()
    override fun startScan() { calls += "startScan"; isScanning.value = true }
    override fun stopScan() { calls += "stopScan"; isScanning.value = false }
    override fun connect(id: String) { calls += "connect:$id" }
    override fun disconnect(id: String) { calls += "disconnect:$id" }
    override fun forget(id: String) { calls += "forget:$id" }
    override fun rename(id: String, nickname: String?) { calls += "rename:$id:$nickname" }
    var screenshotResult: com.lazydevs.agate.core.Screenshot? = null
    override suspend fun screenshot(id: String): com.lazydevs.agate.core.Screenshot? { calls += "screenshot:$id"; return screenshotResult }
    val otherApps = MutableStateFlow<List<String>>(emptyList())
    override val otherCompanionApps: Flow<List<String>> = otherApps
    val errorFlow = kotlinx.coroutines.flow.MutableSharedFlow<com.lazydevs.agate.core.UserError>()
    override val errors: Flow<com.lazydevs.agate.core.UserError> = errorFlow
}

class FakeNotificationsStatus(var granted: Boolean = false) : NotificationsStatus {
    var requests = 0
    var tests = 0
    override val isAccessGranted: Boolean get() = granted
    override fun requestAccess() { requests++ }
    override fun sendTestNotification() { tests++ }
}

class FakeBluetoothAccess(var granted: Boolean = true) : com.lazydevs.agate.connection.BluetoothAccess {
    var grantedCalls = 0
    override val permissions = listOf("BLUETOOTH_CONNECT")
    override val isGranted: Boolean get() = granted
    override fun onGranted() { grantedCalls++ }
}

class FakeCalendarAccess(var granted: Boolean = false) : CalendarAccess {
    var grantedCalls = 0
    override val permissions = listOf("READ_CALENDAR", "WRITE_CALENDAR")
    override val isGranted: Boolean get() = granted
    override fun onGranted() { grantedCalls++ }
}

class FakeCallAccess(var granted: Boolean = false) : CallAccess {
    override val permissions = listOf("READ_PHONE_STATE")
    override val isGranted: Boolean get() = granted
    var grantedCalls = 0
    override fun onGranted() { grantedCalls++ }
}

class FakeVoiceStatus(var permissionGranted: Boolean = false) : VoiceStatus {
    override val permission = "RECORD_AUDIO"
    override val isPermissionGranted: Boolean get() = permissionGranted
    override val isActive = MutableStateFlow(false)
    override var isWanted = false
    var starts = 0
    override fun start() { starts++; isWanted = true; isActive.value = true }
    override fun restoreIfWanted(): Boolean { if (isWanted) isActive.value = true; return isWanted }
}

class FakeCompanionLink(var linked: Boolean = false, var dialog: IntentSender? = null) : CompanionLink {
    var linkRequests = 0
    var dialogClosed = 0
    var presenceObserved = 0
    override val isLinked: Boolean get() = linked
    var lastLinkAddress: String? = null
    override suspend fun requestLink(address: String?): IntentSender? { linkRequests++; lastLinkAddress = address; return if (linked) null else dialog }
    override suspend fun onLinkDialogClosed() { dialogClosed++ }
    override fun observePresence() { presenceObserved++ }
}

class FakeNotificationSettings : NotificationSettings {
    val prefsFlow = MutableStateFlow(NotificationPrefs())
    val appsFlow = MutableStateFlow<List<AppRow>>(emptyList())
    val channelsByPackage = MutableStateFlow<Map<String, AppChannels>>(emptyMap())
    val calls = mutableListOf<String>()
    override val prefs: Flow<NotificationPrefs> = prefsFlow
    override val apps: Flow<List<AppRow>> = appsFlow
    override fun channels(packageName: String): Flow<AppChannels?> = channelsByPackage.map { it[packageName] }
    override fun setSendNotifications(send: Boolean) { calls += "send:$send" }
    override fun setRespectDoNotDisturb(respect: Boolean) { calls += "dnd:$respect" }
    override fun setSkipProgress(skip: Boolean) { calls += "progress:$skip" }
    override fun setAppEnabled(packageName: String, enabled: Boolean) { calls += "app:$packageName:$enabled" }
    override fun setChannelEnabled(packageName: String, channelId: String, enabled: Boolean) { calls += "channel:$packageName:$channelId:$enabled" }
    override fun setAllowDuplicates(packageName: String, allow: Boolean) { calls += "dup:$packageName:$allow" }
    override fun setSendImages(packageName: String, send: Boolean) { calls += "img:$packageName:$send" }
    override fun setQuickReplies(replies: List<String>) { calls += "replies:${replies.joinToString("|")}"; prefsFlow.value = prefsFlow.value.copy(quickReplies = replies) }
    override fun setMuteSoundsWhenConnected(mute: Boolean) { calls += "mutesounds:$mute"; prefsFlow.value = prefsFlow.value.copy(muteSoundsWhenConnected = mute) }
    override fun setSendImages(send: Boolean) { calls += "images:$send"; prefsFlow.value = prefsFlow.value.copy(sendImages = send) }
    override fun setAndroidVibePatterns(use: Boolean) { calls += "androidvibes:$use"; prefsFlow.value = prefsFlow.value.copy(androidVibePatterns = use) }
    override fun setNewAppsEnabled(enabled: Boolean) { calls += "newapps:$enabled"; prefsFlow.value = prefsFlow.value.copy(newAppsEnabled = enabled) }
    override fun setHideContentInLogs(hide: Boolean) { calls += "hidelogs:$hide"; prefsFlow.value = prefsFlow.value.copy(hideContentInLogs = hide) }
    val recentFlow = MutableStateFlow<Map<String, List<com.lazydevs.agate.notifications.RecentNotification>>>(emptyMap())
    override fun setAppMute(packageName: String, mute: com.lazydevs.agate.notifications.AppMute) { calls += "mute:$packageName:$mute" }
    override fun muteAppUntil(packageName: String, untilEpochMillis: Long) { calls += "muteuntil:$packageName:$untilEpochMillis" }
    override fun setAppLook(packageName: String, vibePattern: String?, color: String?, icon: String?) { calls += "look:$packageName:$vibePattern:$color:$icon" }
    override fun recent(packageName: String, limit: Int): Flow<List<com.lazydevs.agate.notifications.RecentNotification>> = recentFlow.map { it[packageName].orEmpty() }
    override fun recentAll(limit: Int): Flow<List<com.lazydevs.agate.notifications.RecentNotification>> =
        recentFlow.map { all -> all.values.flatten().sortedByDescending { it.timestamp }.take(limit) }
    override val vibePatternNames: Flow<List<String>> = MutableStateFlow(listOf("Pulses", "SOS"))
    override val iconOptions = listOf(com.lazydevs.agate.notifications.IconOption("system://images/GENERIC_EMAIL", "Generic Email"))
    override val colorOptions = listOf(com.lazydevs.agate.notifications.ColorOption("Red", "Red"))
    override fun startMuteExpiry(scope: kotlinx.coroutines.CoroutineScope) {}
    val rulesFlow = MutableStateFlow<Map<String, List<com.lazydevs.agate.notifications.MuteRule>>>(emptyMap())
    override fun rules(packageName: String): Flow<List<com.lazydevs.agate.notifications.MuteRule>> = rulesFlow.map { it[packageName].orEmpty() }
    override fun addRule(packageName: String, rule: com.lazydevs.agate.notifications.MuteRule) {
        calls += "rule+:$packageName:${rule.pattern}"
        rulesFlow.value = rulesFlow.value + (packageName to rulesFlow.value[packageName].orEmpty() + rule.copy(id = rulesFlow.value.values.sumOf { it.size } + 1L))
    }
    override fun deleteRule(packageName: String, rule: com.lazydevs.agate.notifications.MuteRule) {
        calls += "rule-:$packageName:${rule.id}"
        rulesFlow.value = rulesFlow.value + (packageName to rulesFlow.value[packageName].orEmpty().filter { it.id != rule.id })
    }
}

class FakeCalendarRepository : CalendarRepository {
    val calendarsFlow = MutableStateFlow<List<CalendarRow>>(emptyList())
    val remindersFlow = MutableStateFlow(true)
    val calls = mutableListOf<String>()
    override val calendars: Flow<List<CalendarRow>> = calendarsFlow
    override val reminders: StateFlow<Boolean> = remindersFlow
    val optionsFlow = MutableStateFlow(com.lazydevs.agate.calendar.CalendarOptions())
    override val options: Flow<com.lazydevs.agate.calendar.CalendarOptions> = optionsFlow
    override fun setCalendarEnabled(id: Int, enabled: Boolean) { calls += "cal:$id:$enabled" }
    override fun setReminders(enabled: Boolean) { calls += "reminders:$enabled" }
    override fun setPins(enabled: Boolean) { calls += "pins:$enabled"; optionsFlow.value = optionsFlow.value.copy(pins = enabled) }
    override fun setShowDeclined(show: Boolean) { calls += "declined:$show"; optionsFlow.value = optionsFlow.value.copy(showDeclined = show) }
    override fun setPinColors(enabled: Boolean) { calls += "colors:$enabled"; optionsFlow.value = optionsFlow.value.copy(pinColors = enabled) }
}

/** An IntentSender instance for tests: the Android stub has no usable constructor, so skip it. */
fun fakeIntentSender(): IntentSender = org.objenesis.ObjenesisStd().newInstance(IntentSender::class.java)

class FakeLockerRepository : com.lazydevs.agate.apps.LockerRepository {
    val appsFlow = MutableStateFlow<List<com.lazydevs.agate.apps.LockerAppRow>>(emptyList())
    var installResult: com.lazydevs.agate.apps.InstallResult = com.lazydevs.agate.apps.InstallResult.Installed
    var removeResult = true
    val calls = mutableListOf<String>()
    override val apps: Flow<List<com.lazydevs.agate.apps.LockerAppRow>> = appsFlow
    override suspend fun install(pbw: kotlinx.io.files.Path, granted: Map<String, Boolean>): com.lazydevs.agate.apps.InstallResult {
        calls += "install:${pbw.name}" + if (granted.isEmpty()) "" else ":" + granted.entries.sortedBy { it.key }.joinToString(",") { "${it.key}=${it.value}" }
        return installResult
    }
    var reviewResult = listOf<com.lazydevs.agate.apps.PermissionAsk>()
    override suspend fun review(pbw: kotlinx.io.files.Path): List<com.lazydevs.agate.apps.PermissionAsk> = reviewResult
    override suspend fun setOrder(id: String, order: Int) { calls += "order:$id:$order" }
    override suspend fun launch(id: String) { calls += "launch:$id" }
    override suspend fun remove(id: String): Boolean { calls += "remove:$id"; return removeResult }
    var configPage: com.lazydevs.agate.apps.ConfigPage = com.lazydevs.agate.apps.ConfigPage.Url("https://example.com/config")
    override suspend fun configurationPage(id: String): com.lazydevs.agate.apps.ConfigPage { calls += "config:$id"; return configPage }
    override suspend fun configurationClosed(id: String, data: String) { calls += "closed:$id:$data" }
    val configScripts = kotlinx.coroutines.flow.MutableStateFlow<Map<String, com.lazydevs.agate.apps.ConfigScript>>(emptyMap())
    override fun configScripts(id: String, title: String) = configScripts
    val requests = MutableStateFlow<List<com.lazydevs.agate.apps.PermissionRequest>>(emptyList())
    override val permissionRequests: Flow<List<com.lazydevs.agate.apps.PermissionRequest>> = requests
    override suspend fun decidePermissions(id: String, decisions: Map<String, Boolean>) { calls += "decide:$id:$decisions" }
    val permissions = MutableStateFlow<List<com.lazydevs.agate.apps.AppPermission>?>(null)
    override fun permissions(id: String): Flow<List<com.lazydevs.agate.apps.AppPermission>?> = permissions
}


class FakeDeveloperRepository : com.lazydevs.agate.developer.DeveloperRepository {
    override val watchConnected = MutableStateFlow(false)
    override val active = MutableStateFlow(false)
    override val error = MutableStateFlow<String?>(null)
    override val phoneAddress = MutableStateFlow<String?>(null)
    val calls = mutableListOf<String>()
    override suspend fun start() { calls += "start"; active.value = true }
    override suspend fun stop() { calls += "stop"; active.value = false }
}


class FakeWatchSettingsRepository : com.lazydevs.agate.settings.WatchSettingsRepository {
    val prefsFlow = MutableStateFlow<List<com.lazydevs.agate.settings.PrefRow>>(emptyList())
    val vibesFlow = MutableStateFlow(com.lazydevs.agate.settings.VibeOverrides(emptyList(), null, null))
    val calls = mutableListOf<String>()
    override val prefs: Flow<List<com.lazydevs.agate.settings.PrefRow>> = prefsFlow
    override val vibes: Flow<com.lazydevs.agate.settings.VibeOverrides> = vibesFlow
    override fun setToggle(id: String, value: Boolean) { calls += "toggle:$id:$value" }
    override fun setChoice(id: String, code: Int) { calls += "choice:$id:$code" }
    override fun setNumber(id: String, value: Long) { calls += "number:$id:$value" }
    override fun setColor(id: String, rgb: UInt) { calls += "color:$id:${rgb.toString(16)}" }
    override fun setShortcut(id: String, uuid: String?) { calls += "shortcut:$id:$uuid" }
    override fun setSchedule(id: String, fromHour: Int, fromMinute: Int, toHour: Int, toMinute: Int) { calls += "schedule:$id:$fromHour:$fromMinute-$toHour:$toMinute" }
    override suspend fun resetToDefaults() { calls += "reset" }
    override fun setNotificationVibe(pattern: String?) { calls += "nvibe:$pattern" }
    override fun setCalendarVibe(pattern: String?) { calls += "cvibe:$pattern" }
    override fun addVibePattern(name: String, timings: List<Long>) {
        calls += "vibe+:$name:${timings.joinToString(",")}"
        val v = vibesFlow.value
        vibesFlow.value = v.copy(patterns = v.patterns + name, details = v.details + com.lazydevs.agate.settings.VibePatternRow(name, timings, false))
    }
    override fun deleteVibePattern(name: String) {
        calls += "vibe-:$name"
        val v = vibesFlow.value
        vibesFlow.value = v.copy(patterns = v.patterns - name, details = v.details.filter { it.name != name })
    }
}

class FakeContactsRepository(var granted: Boolean = true) : com.lazydevs.agate.contacts.ContactsRepository {
    var all = listOf<com.lazydevs.agate.contacts.ContactRow>()
    val patternsFlow = MutableStateFlow(listOf("Double", "Triple"))
    val calls = mutableListOf<String>()
    var loads = 0
    override val isGranted: Boolean get() = granted
    override val vibePatterns: Flow<List<String>> = patternsFlow
    override suspend fun contacts(query: String, onlyNotified: Boolean): List<com.lazydevs.agate.contacts.ContactRow> {
        loads++
        return all.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }.filter { !onlyNotified || it.notificationCount > 0 }
    }
    override fun update(id: String, mute: com.lazydevs.agate.contacts.ContactMute, vibePattern: String?) {
        calls += "contact:$id:$mute:$vibePattern"
        all = all.map { if (it.id == id) it.copy(mute = mute, vibePattern = vibePattern) else it }
    }
}

class FakeFirmwareRepository : com.lazydevs.agate.firmware.FirmwareRepository {
    val stateFlow = MutableStateFlow(com.lazydevs.agate.firmware.FirmwareState())
    val installed = mutableListOf<String>()
    override val state: Flow<com.lazydevs.agate.firmware.FirmwareState> = stateFlow
    override suspend fun install(pbz: kotlinx.io.files.Path) { installed += pbz.name }
    var checks = 0
    var onlineInstalls = 0
    override suspend fun checkForUpdate() { checks++ }
    override suspend fun installUpdate() { onlineInstalls++ }
}


class FakeWeatherAccess(var granted: Boolean = false, var backgroundGranted: Boolean = true) : com.lazydevs.agate.weather.WeatherAccess {
    override val permissions = listOf("ACCESS_COARSE_LOCATION", "ACCESS_FINE_LOCATION")
    override val isGranted: Boolean get() = granted
    override val backgroundPermission: String? = "ACCESS_BACKGROUND_LOCATION"
    override val isBackgroundGranted: Boolean get() = backgroundGranted
}

class FakeWeatherRepository : com.lazydevs.agate.weather.WeatherRepository {
    val stateFlow = MutableStateFlow(com.lazydevs.agate.weather.WeatherState())
    var refreshes = 0
    var refreshResult = true
    override val state: Flow<com.lazydevs.agate.weather.WeatherState> = stateFlow
    override fun setEnabled(enabled: Boolean) { stateFlow.value = stateFlow.value.copy(enabled = enabled) }
    override suspend fun refresh(): Boolean { refreshes++; return refreshResult }
    override fun start(scope: kotlinx.coroutines.CoroutineScope) {}
    var searchResults = emptyList<com.lazydevs.agate.weather.WeatherPlace>()
    val searches = mutableListOf<String>()
    override fun setUseCurrentLocation(use: Boolean) { stateFlow.value = stateFlow.value.copy(useCurrentLocation = use) }
    override fun addPlace(place: com.lazydevs.agate.weather.WeatherPlace) { stateFlow.value = stateFlow.value.copy(places = stateFlow.value.places.filterNot { it.id == place.id } + place) }
    override fun removePlace(id: String) { stateFlow.value = stateFlow.value.copy(places = stateFlow.value.places.filterNot { it.id == id }) }
    override fun setRefreshMinutes(minutes: Int) { stateFlow.value = stateFlow.value.copy(refreshMinutes = minutes) }
    override fun setAnswerBrokenApps(answer: Boolean) { stateFlow.value = stateFlow.value.copy(answerBrokenApps = answer) }
    override suspend fun searchPlaces(query: String): List<com.lazydevs.agate.weather.WeatherPlace> { searches += query; return searchResults }
}


class FakeStoreRepository : com.lazydevs.agate.store.StoreRepository {
    override val sources = com.lazydevs.agate.store.StoreSource.ALL
    val sourceFlow = MutableStateFlow(com.lazydevs.agate.store.StoreSource.CORE)
    override val source: Flow<com.lazydevs.agate.store.StoreSource> = sourceFlow
    var homes = mutableMapOf<com.lazydevs.agate.apps.LockerAppKind, com.lazydevs.agate.store.StoreHome>()
    var searchHits = listOf<com.lazydevs.agate.store.StoreApp>()
    var searches = mutableListOf<String>()
    var apps = mutableMapOf<String, com.lazydevs.agate.store.StoreApp>()
    var platform: String? = "gabbro"
    var installResult: com.lazydevs.agate.apps.InstallResult = com.lazydevs.agate.apps.InstallResult.Installed
    val installed = mutableListOf<String>()
    override fun selectSource(id: String) { sourceFlow.value = sources.first { it.id == id } }
    override suspend fun home(kind: com.lazydevs.agate.apps.LockerAppKind) = homes[kind] ?: com.lazydevs.agate.store.StoreHome(emptyList())
    override suspend fun page(url: String) = com.lazydevs.agate.store.StorePage(emptyList(), null)
    override suspend fun search(query: String, kind: com.lazydevs.agate.apps.LockerAppKind?): List<com.lazydevs.agate.store.StoreApp> { searches += query; return searchHits }
    override suspend fun app(id: String) = apps[id]
    var byUuid = mutableMapOf<String, com.lazydevs.agate.store.StoreApp>()
    override suspend fun appByUuid(uuid: String) = byUuid[uuid]
    override suspend fun watchPlatform() = platform
    override suspend fun install(app: com.lazydevs.agate.store.StoreApp): com.lazydevs.agate.apps.InstallResult { installed += app.id; return installResult }
    /** What the downloaded pbw declares; the review is skipped when empty. */
    var asks = listOf<com.lazydevs.agate.apps.PermissionAsk>()
    var granted: Map<String, Boolean>? = null
    override suspend fun install(
        app: com.lazydevs.agate.store.StoreApp,
        review: suspend (List<com.lazydevs.agate.apps.PermissionAsk>) -> Map<String, Boolean>?,
    ): com.lazydevs.agate.apps.InstallResult? {
        granted = if (asks.isEmpty()) emptyMap() else review(asks) ?: return null
        installed += app.id
        return installResult
    }
}

fun storeApp(id: String, title: String = id, platforms: Set<String> = emptySet(), uuid: String = "uuid-$id", version: String? = null) = com.lazydevs.agate.store.StoreApp(
    id = id, uuid = uuid, title = title, author = "dev", kind = com.lazydevs.agate.apps.LockerAppKind.Watchface, iconUrl = null, listImageUrl = null,
    screenshots = emptyList(), hearts = 1, description = "", category = "", pbwUrl = "https://x/$id.pbw", platforms = platforms, version = version,
)

class FakeHealthRepository : com.lazydevs.agate.health.HealthRepository {
    val profileFlow = MutableStateFlow<com.lazydevs.agate.health.HealthProfile?>(com.lazydevs.agate.health.HealthProfile())
    val summaryFlow = MutableStateFlow(com.lazydevs.agate.health.HealthSummary())
    val connectedFlow = MutableStateFlow(false)
    var syncs = 0
    override val profile: Flow<com.lazydevs.agate.health.HealthProfile?> = profileFlow
    override val summary: Flow<com.lazydevs.agate.health.HealthSummary> = summaryFlow
    override val connected: Flow<Boolean> = connectedFlow
    override suspend fun updateProfile(profile: com.lazydevs.agate.health.HealthProfile) { profileFlow.value = profile }
    override suspend fun sync() { syncs++ }
    override fun start(scope: kotlinx.coroutines.CoroutineScope) {}
    val reports = mutableListOf<Pair<com.lazydevs.agate.health.HealthRange, Int>>()
    override suspend fun report(range: com.lazydevs.agate.health.HealthRange, offset: Int): com.lazydevs.agate.health.RangeReport {
        reports += range to offset
        return com.lazydevs.agate.health.RangeReport(range, offset, "2026-12-01", "2026-12-07")
    }
}

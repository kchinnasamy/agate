package com.lazydevs.gravel.testing

import android.content.IntentSender
import com.lazydevs.gravel.calendar.CalendarAccess
import com.lazydevs.gravel.calendar.CalendarRepository
import com.lazydevs.gravel.calendar.CalendarRow
import com.lazydevs.gravel.calls.CallAccess
import com.lazydevs.gravel.companion.CompanionLink
import com.lazydevs.gravel.core.WatchRepository
import com.lazydevs.gravel.core.WatchSummary
import com.lazydevs.gravel.notifications.AppChannels
import com.lazydevs.gravel.notifications.AppRow
import com.lazydevs.gravel.notifications.NotificationPrefs
import com.lazydevs.gravel.notifications.NotificationSettings
import com.lazydevs.gravel.notifications.NotificationsStatus
import com.lazydevs.gravel.voice.VoiceStatus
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
}

class FakeNotificationsStatus(var granted: Boolean = false) : NotificationsStatus {
    var requests = 0
    var tests = 0
    override val isAccessGranted: Boolean get() = granted
    override fun requestAccess() { requests++ }
    override fun sendTestNotification() { tests++ }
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
    override suspend fun requestLink(): IntentSender? { linkRequests++; return if (linked) null else dialog }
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
}

class FakeCalendarRepository : CalendarRepository {
    val calendarsFlow = MutableStateFlow<List<CalendarRow>>(emptyList())
    val remindersFlow = MutableStateFlow(true)
    val calls = mutableListOf<String>()
    override val calendars: Flow<List<CalendarRow>> = calendarsFlow
    override val reminders: StateFlow<Boolean> = remindersFlow
    override fun setCalendarEnabled(id: Int, enabled: Boolean) { calls += "cal:$id:$enabled" }
    override fun setReminders(enabled: Boolean) { calls += "reminders:$enabled" }
}

/** An IntentSender instance for tests: the Android stub has no usable constructor, so skip it. */
fun fakeIntentSender(): IntentSender = org.objenesis.ObjenesisStd().newInstance(IntentSender::class.java)

class FakeLockerRepository : com.lazydevs.gravel.apps.LockerRepository {
    val appsFlow = MutableStateFlow<List<com.lazydevs.gravel.apps.LockerAppRow>>(emptyList())
    var installResult: com.lazydevs.gravel.apps.InstallResult = com.lazydevs.gravel.apps.InstallResult.Installed
    var removeResult = true
    val calls = mutableListOf<String>()
    override val apps: Flow<List<com.lazydevs.gravel.apps.LockerAppRow>> = appsFlow
    override suspend fun install(pbw: java.io.File): com.lazydevs.gravel.apps.InstallResult { calls += "install:${pbw.name}"; return installResult }
    override suspend fun launch(id: String) { calls += "launch:$id" }
    override suspend fun remove(id: String): Boolean { calls += "remove:$id"; return removeResult }
    var configPage: com.lazydevs.gravel.apps.ConfigPage = com.lazydevs.gravel.apps.ConfigPage.Url("https://example.com/config")
    override suspend fun configurationPage(id: String): com.lazydevs.gravel.apps.ConfigPage { calls += "config:$id"; return configPage }
    override suspend fun configurationClosed(id: String, data: String) { calls += "closed:$id:$data" }
}


class FakeDeveloperRepository : com.lazydevs.gravel.developer.DeveloperRepository {
    override val watchConnected = MutableStateFlow(false)
    override val active = MutableStateFlow(false)
    override val error = MutableStateFlow<String?>(null)
    override val phoneAddress = MutableStateFlow<String?>(null)
    val calls = mutableListOf<String>()
    override suspend fun start() { calls += "start"; active.value = true }
    override suspend fun stop() { calls += "stop"; active.value = false }
}


class FakeWatchSettingsRepository : com.lazydevs.gravel.settings.WatchSettingsRepository {
    val prefsFlow = MutableStateFlow<List<com.lazydevs.gravel.settings.PrefRow>>(emptyList())
    val vibesFlow = MutableStateFlow(com.lazydevs.gravel.settings.VibeOverrides(emptyList(), null, null))
    val calls = mutableListOf<String>()
    override val prefs: Flow<List<com.lazydevs.gravel.settings.PrefRow>> = prefsFlow
    override val vibes: Flow<com.lazydevs.gravel.settings.VibeOverrides> = vibesFlow
    override fun setToggle(id: String, value: Boolean) { calls += "toggle:$id:$value" }
    override fun setChoice(id: String, code: Int) { calls += "choice:$id:$code" }
    override fun setNumber(id: String, value: Long) { calls += "number:$id:$value" }
    override fun setColor(id: String, rgb: UInt) { calls += "color:$id:${rgb.toString(16)}" }
    override fun setNotificationVibe(pattern: String?) { calls += "nvibe:$pattern" }
    override fun setCalendarVibe(pattern: String?) { calls += "cvibe:$pattern" }
}

class FakeFirmwareRepository : com.lazydevs.gravel.firmware.FirmwareRepository {
    val stateFlow = MutableStateFlow(com.lazydevs.gravel.firmware.FirmwareState())
    val installed = mutableListOf<String>()
    override val state: Flow<com.lazydevs.gravel.firmware.FirmwareState> = stateFlow
    override suspend fun install(pbz: java.io.File) { installed += pbz.name }
}


class FakeWeatherAccess(var granted: Boolean = false) : com.lazydevs.gravel.weather.WeatherAccess {
    override val permissions = listOf("ACCESS_COARSE_LOCATION", "ACCESS_FINE_LOCATION")
    override val isGranted: Boolean get() = granted
}

class FakeWeatherRepository : com.lazydevs.gravel.weather.WeatherRepository {
    val stateFlow = MutableStateFlow(com.lazydevs.gravel.weather.WeatherState())
    var refreshes = 0
    var refreshResult = true
    override val state: Flow<com.lazydevs.gravel.weather.WeatherState> = stateFlow
    override fun setEnabled(enabled: Boolean) { stateFlow.value = stateFlow.value.copy(enabled = enabled) }
    override suspend fun refresh(): Boolean { refreshes++; return refreshResult }
    override fun start(scope: kotlinx.coroutines.CoroutineScope) {}
}


class FakeStoreRepository : com.lazydevs.gravel.store.StoreRepository {
    override val sources = com.lazydevs.gravel.store.StoreSource.ALL
    val sourceFlow = MutableStateFlow(com.lazydevs.gravel.store.StoreSource.CORE)
    override val source: Flow<com.lazydevs.gravel.store.StoreSource> = sourceFlow
    var homes = mutableMapOf<com.lazydevs.gravel.apps.LockerAppKind, com.lazydevs.gravel.store.StoreHome>()
    var searchHits = listOf<com.lazydevs.gravel.store.StoreApp>()
    var searches = mutableListOf<String>()
    var apps = mutableMapOf<String, com.lazydevs.gravel.store.StoreApp>()
    var platform: String? = "gabbro"
    var installResult: com.lazydevs.gravel.apps.InstallResult = com.lazydevs.gravel.apps.InstallResult.Installed
    val installed = mutableListOf<String>()
    override fun selectSource(id: String) { sourceFlow.value = sources.first { it.id == id } }
    override suspend fun home(kind: com.lazydevs.gravel.apps.LockerAppKind) = homes[kind] ?: com.lazydevs.gravel.store.StoreHome(emptyList())
    override suspend fun page(url: String) = com.lazydevs.gravel.store.StorePage(emptyList(), null)
    override suspend fun search(query: String, kind: com.lazydevs.gravel.apps.LockerAppKind?): List<com.lazydevs.gravel.store.StoreApp> { searches += query; return searchHits }
    override suspend fun app(id: String) = apps[id]
    override suspend fun watchPlatform() = platform
    override suspend fun install(app: com.lazydevs.gravel.store.StoreApp): com.lazydevs.gravel.apps.InstallResult { installed += app.id; return installResult }
}

fun storeApp(id: String, title: String = id, platforms: Set<String> = emptySet(), uuid: String = "uuid-$id") = com.lazydevs.gravel.store.StoreApp(
    id = id, uuid = uuid, title = title, author = "dev", kind = com.lazydevs.gravel.apps.LockerAppKind.Watchface, iconUrl = null, listImageUrl = null,
    screenshots = emptyList(), hearts = 1, description = "", category = "", pbwUrl = "https://x/$id.pbw", platforms = platforms,
)

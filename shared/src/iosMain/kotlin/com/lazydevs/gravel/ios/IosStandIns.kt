package com.lazydevs.gravel.ios

import com.lazydevs.gravel.calendar.CalendarAccess
import com.lazydevs.gravel.calls.CallAccess
import com.lazydevs.gravel.companion.CompanionLink
import com.lazydevs.gravel.companion.SystemDialog
import com.lazydevs.gravel.connection.BluetoothAccess
import com.lazydevs.gravel.developer.DeveloperRepository
import com.lazydevs.gravel.notifications.NotificationsStatus
import com.lazydevs.gravel.notifications.TempMuteStore
import com.lazydevs.gravel.settings.AlertPrefs
import com.lazydevs.gravel.voice.VoiceStatus
import com.lazydevs.gravel.weather.WeatherAccess
import com.lazydevs.gravel.weather.WeatherPlace
import com.lazydevs.gravel.weather.WeatherRepository
import com.lazydevs.gravel.weather.WeatherState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import platform.Foundation.NSUserDefaults

/*
 * iOS counterparts for the Android-only pieces. iOS relays notifications to the watch itself
 * (ANCS), asks for Bluetooth on first use, and has no companion-device role, so those report
 * ready. Calendar, calls, dictation and weather are not built for iOS yet and report unavailable.
 */

internal object IosNotificationsStatus : NotificationsStatus {
    override val isAccessGranted: Boolean = true
    override fun requestAccess() = Unit
    override fun sendTestNotification() = Unit
}

internal object IosBluetoothAccess : BluetoothAccess {
    override val permissions: List<String> = emptyList()
    override val isGranted: Boolean = true
    override fun onGranted() = Unit
}

internal object IosCompanionLink : CompanionLink {
    override val isLinked: Boolean = true
    override suspend fun requestLink(address: String?): SystemDialog? = null
    override suspend fun onLinkDialogClosed() = Unit
    override fun observePresence() = Unit
}

internal object IosCalendarAccess : CalendarAccess {
    override val permissions: List<String> = emptyList()
    override val isGranted: Boolean = false
    override fun onGranted() = Unit
}

internal object IosCallAccess : CallAccess {
    override val permissions: List<String> = emptyList()
    override val isGranted: Boolean = false
    override fun onGranted() = Unit
}

internal object IosVoiceStatus : VoiceStatus {
    override val permission: String = ""
    override val isPermissionGranted: Boolean = false
    override val isActive: StateFlow<Boolean> = MutableStateFlow(false)
    override val isWanted: Boolean = false
    override fun start() = Unit
    override fun restoreIfWanted(): Boolean = false
}

internal object IosWeatherAccess : WeatherAccess {
    override val permissions: List<String> = emptyList()
    override val isGranted: Boolean = false
    override val backgroundPermission: String? = null
    override val isBackgroundGranted: Boolean = false
}

internal object IosWeatherRepository : WeatherRepository {
    override val state: Flow<WeatherState> = flowOf(WeatherState(enabled = false))
    override fun setEnabled(enabled: Boolean) = Unit
    override suspend fun refresh(): Boolean = false
    override fun start(scope: CoroutineScope) = Unit
    override fun setUseCurrentLocation(use: Boolean) = Unit
    override fun addPlace(place: WeatherPlace) = Unit
    override fun removePlace(id: String) = Unit
    override fun setRefreshMinutes(minutes: Int) = Unit
    override fun setAnswerBrokenApps(answer: Boolean) = Unit
    override suspend fun searchPlaces(query: String): List<WeatherPlace> = emptyList()
}

internal object IosDeveloperRepository : DeveloperRepository {
    override val watchConnected: Flow<Boolean> = flowOf(false)
    override val active: Flow<Boolean> = flowOf(false)
    override val error: Flow<String?> = flowOf(null)
    override val phoneAddress: Flow<String?> = flowOf(null)
    override suspend fun start() = Unit
    override suspend fun stop() = Unit
}

/** The full-charge alert switch, kept in the app's defaults. */
internal class DefaultsAlertPrefs(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) : AlertPrefs {
    private val value = MutableStateFlow(defaults.boolForKey(KEY))
    override val notifyFullCharge: Flow<Boolean> = value.asStateFlow()
    override fun isNotifyFullCharge(): Boolean = value.value
    override fun setNotifyFullCharge(enabled: Boolean) {
        defaults.setBool(enabled, KEY)
        value.value = enabled
    }
    private companion object { const val KEY = "notify_full_charge" }
}

/** Notification apps are an Android feature; mutes only need to last the session. */
internal class MemoryTempMuteStore : TempMuteStore {
    private val mutes = MutableStateFlow<Map<String, Long>>(emptyMap())
    override val untilByPackage: Flow<Map<String, Long>> = mutes.asStateFlow()
    override fun current(): Map<String, Long> = mutes.value
    override fun set(packageName: String, untilEpochMillis: Long) { mutes.value = mutes.value + (packageName to untilEpochMillis) }
    override fun remove(packageName: String) { mutes.value = mutes.value - packageName }
}

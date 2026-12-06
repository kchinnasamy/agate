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
 * ready. Dictation and the developer connection are not built for iOS yet.
 */

internal object IosNotificationsStatus : NotificationsStatus {
    override val isAccessGranted: Boolean = true
    override val canSendTest: Boolean = false
    override val readsPhoneNotifications: Boolean = false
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

/** iOS shows incoming calls on the watch itself (ANCS); there is nothing for Gravel to ask for. */
internal object IosCallAccess : CallAccess {
    override val permissions: List<String> = emptyList()
    override val isGranted: Boolean = true
    override fun onGranted() = Unit
}

/** Dictation needs a Speex decoder and Apple's speech recognizer; not built yet, so the row is hidden. */
internal object IosVoiceStatus : VoiceStatus {
    override val isSupported: Boolean = false
    override val permission: String = ""
    override val isPermissionGranted: Boolean = false
    override val isActive: StateFlow<Boolean> = MutableStateFlow(false)
    override val isWanted: Boolean = false
    override fun start() = Unit
    override fun restoreIfWanted(): Boolean = false
}

internal object IosDeveloperRepository : DeveloperRepository {
    override val isSupported: Boolean = false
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

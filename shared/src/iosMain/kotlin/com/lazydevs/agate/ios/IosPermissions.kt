package com.lazydevs.agate.ios

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import com.lazydevs.agate.calendar.CalendarAccess
import com.lazydevs.agate.voice.VoiceStatus
import com.lazydevs.agate.weather.GeoPoint
import com.lazydevs.agate.weather.LocationSource
import com.lazydevs.agate.weather.WeatherAccess
import io.rebble.libpebblecommon.connection.LibPebble
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLLocationAccuracyKilometer
import platform.EventKit.EKAuthorizationStatusNotDetermined
import platform.EventKit.EKEntityType
import platform.EventKit.EKEventStore
import platform.Foundation.NSError
import platform.Foundation.NSOperatingSystemVersion
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSURL
import platform.Speech.SFSpeechRecognizer
import platform.Speech.SFSpeechRecognizerAuthorizationStatus
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds

/** Permission names the shared screens pass around on iOS. */
object IosPermissions {
    const val CALENDAR = "ios.calendar"
    const val LOCATION = "ios.location"
    const val SPEECH = "ios.speech"
}

internal fun openAppSettings() {
    NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let {
        UIApplication.sharedApplication.openURL(it, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}

private fun onMain(block: () -> Unit) = dispatch_async(dispatch_get_main_queue(), block)

/** Calendar access through EventKit; libpebble3 reads the events itself once granted. */
@OptIn(ExperimentalForeignApi::class)
internal class IosCalendarAccess(private val lib: LibPebble) : CalendarAccess {
    private val store = EKEventStore()
    private fun status() = EKEventStore.authorizationStatusForEntityType(EKEntityType.EKEntityTypeEvent)

    override val permissions: List<String> = listOf(IosPermissions.CALENDAR)
    // Full access (iOS 17) and the older "authorized" share the value 3.
    override val isGranted: Boolean get() = status() == 3L
    override fun onGranted() = lib.doStuffAfterPermissionsGranted()

    fun request(done: () -> Unit) {
        if (status() != EKAuthorizationStatusNotDetermined) {
            if (!isGranted) openAppSettings()
            done(); return
        }
        val callback: (Boolean, NSError?) -> Unit = { granted, _ -> onMain { if (granted) onGranted(); done() } }
        val ios17 = NSProcessInfo.processInfo.isOperatingSystemAtLeastVersion(
            kotlinx.cinterop.cValue<NSOperatingSystemVersion> { majorVersion = 17; minorVersion = 0; patchVersion = 0 },
        )
        if (ios17) store.requestFullAccessToEventsWithCompletion(callback)
        else @Suppress("DEPRECATION") store.requestAccessToEntityType(EKEntityType.EKEntityTypeEvent, callback)
    }
}

/**
 * Watch dictation on iOS needs only the speech-recognition permission: the audio comes from the
 * watch, not the microphone, and there is no service to keep running. So "active" means granted.
 */
internal class IosSpeechAccess : VoiceStatus {
    private fun status() = SFSpeechRecognizer.authorizationStatus()
    private fun authorized() =
        status() == SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusAuthorized

    private val active = MutableStateFlow(authorized())

    override val permission: String = IosPermissions.SPEECH
    override val isPermissionGranted: Boolean get() = authorized()
    override val isActive: StateFlow<Boolean> = active.asStateFlow()
    override val isWanted: Boolean get() = authorized()
    override fun start() { active.value = authorized() }
    override fun restoreIfWanted(): Boolean { start(); return active.value }

    fun request(done: () -> Unit) {
        if (status() != SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusNotDetermined) {
            if (!authorized()) openAppSettings()
            start(); done(); return
        }
        SFSpeechRecognizer.requestAuthorization { _ -> onMain { start(); done() } }
    }
}

/** CoreLocation: the permission, and one coarse fix at a time for the weather. Create on the main thread. */
@OptIn(ExperimentalForeignApi::class)
internal class IosLocation : WeatherAccess, LocationSource {
    private var pendingAuth: (() -> Unit)? = null
    private var pendingFix: CancellableContinuation<GeoPoint?>? = null

    /** Objective-C delegate; kept apart because a Kotlin class can't mix in NSObject. */
    private val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
            if (status() == kCLAuthorizationStatusNotDetermined) return
            pendingAuth?.invoke()
            pendingAuth = null
        }

        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) =
            finish((didUpdateLocations.lastOrNull() as? CLLocation)?.toPoint())

        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) = finish(null)
    }

    private val manager = CLLocationManager().also {
        it.delegate = delegate
        it.desiredAccuracy = kCLLocationAccuracyKilometer
    }

    private fun status(): CLAuthorizationStatus = manager.authorizationStatus

    override val permissions: List<String> = listOf(IosPermissions.LOCATION)
    override val isGranted: Boolean get() = status() == kCLAuthorizationStatusAuthorizedWhenInUse || status() == kCLAuthorizationStatusAuthorizedAlways
    // iOS refreshes weather while the app runs; there is no separate background grant to ask for.
    override val backgroundPermission: String? = null
    override val isBackgroundGranted: Boolean = true

    fun request(done: () -> Unit) {
        when (status()) {
            kCLAuthorizationStatusNotDetermined -> { pendingAuth = done; manager.requestWhenInUseAuthorization() }
            kCLAuthorizationStatusDenied -> { openAppSettings(); done() }
            else -> done()
        }
    }

    override suspend fun current(): GeoPoint? = withContext(Dispatchers.Main) {
        if (!isGranted) return@withContext null
        withTimeoutOrNull(20.seconds) {
            suspendCancellableCoroutine { cont ->
                pendingFix?.takeIf { it.isActive }?.resume(null)
                pendingFix = cont
                manager.requestLocation()
            }
        } ?: manager.location?.toPoint()
    }

    private fun finish(fix: GeoPoint?) {
        pendingFix?.takeIf { it.isActive }?.resume(fix)
        pendingFix = null
    }

    private fun CLLocation.toPoint(): GeoPoint = coordinate.useContents { GeoPoint(latitude, longitude) }
}

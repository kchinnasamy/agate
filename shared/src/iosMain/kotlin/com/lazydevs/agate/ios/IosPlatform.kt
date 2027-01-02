package com.lazydevs.agate.ios

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import com.lazydevs.agate.companion.SystemDialog
import com.lazydevs.agate.core.Screenshot
import com.lazydevs.agate.ui.AgatePlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.io.files.Path
import platform.Foundation.NSBundle
import platform.Foundation.NSURL
import com.lazydevs.agate.voice.rebble.RebbleVoice
import kotlinx.coroutines.MainScope
import platform.darwin.NSObject
import platform.UIKit.UIWindow
import platform.AuthenticationServices.ASWebAuthenticationPresentationContextProvidingProtocol
import platform.AuthenticationServices.ASWebAuthenticationSession
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UniformTypeIdentifiers.UTTypeData
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.UniformTypeIdentifiers.UTTypePlainText

/**
 * The iOS side of [AgatePlatform]. iOS asks for permissions when a feature is first used, so
 * a permission request asks for it then (or opens Settings once refused). Files go through document
 * pickers and the share sheet ([IosFiles]).
 */
class IosPlatform internal constructor(private val graph: IosGraph) : AgatePlatform {
    override val version: String =
        NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""

    /** Held while the sheet is up; the system drops a session nothing references. */
    private var rebbleSession: ASWebAuthenticationSession? = null
    private val anchorProvider = SignInAnchor()

    /**
     * The system sign-in sheet catches Rebble's pebble:// answer itself, so Agate registers no URL
     * scheme and can't clash with another Pebble app; Google sign-in works there, unlike a web view.
     */
    override fun openRebbleSignIn() {
        val session = ASWebAuthenticationSession(
            uRL = NSURL(string = RebbleVoice.SIGN_IN_PAGE),
            callbackURLScheme = "pebble",
        ) { url, _ ->
            rebbleSession = null
            val link = url?.absoluteString ?: return@ASWebAuthenticationSession
            MainScope().launch { graph.rebbleVoice.signIn(link) }
        }
        session.presentationContextProvider = anchorProvider
        rebbleSession = session
        session.start()
    }


    @Composable
    override fun rememberPermissionRequest(anyGrantSuffices: Boolean, onResult: () -> Unit): (List<String>) -> Unit = { permissions ->
        when {
            IosPermissions.CALENDAR in permissions -> (graph.calendarAccess as IosCalendarAccess).request(onResult)
            IosPermissions.LOCATION in permissions -> graph.location.request(onResult)
            IosPermissions.SPEECH in permissions -> graph.speech.request(onResult)
            else -> onResult()
        }
    }

    @Composable
    override fun rememberSystemDialog(onClosed: () -> Unit): (SystemDialog) -> Unit = { onClosed() }

    @Composable
    override fun rememberFilePicker(onPicked: suspend (Path?) -> Unit): () -> Unit {
        val scope = rememberCoroutineScope()
        val latest by rememberUpdatedState(onPicked)
        return { IosFiles.pick(listOf(UTTypeItem)) { path -> scope.launch { latest(path) } } }
    }

    /** Like Android, a cancelled picker reports nothing; only a failed save reports false. */
    @Composable
    override fun rememberTextExport(onDone: (Boolean) -> Unit): (String, String) -> Unit {
        val latest by rememberUpdatedState(onDone)
        return { fileName, text -> IosFiles.export(fileName, text) { ok -> ok?.let(latest) } }
    }

    @Composable
    override fun rememberTextImport(onText: (String?) -> Unit): () -> Unit {
        val scope = rememberCoroutineScope()
        val latest by rememberUpdatedState(onText)
        return {
            IosFiles.pick(listOf(UTTypeJSON, UTTypePlainText, UTTypeData)) { path ->
                scope.launch { latest(withContext(Dispatchers.IO) { IosFiles.readText(path) }) }
            }
        }
    }

    /** iOS cannot reliably play a watch pattern on the phone, and Macs have no motor; the preview is hidden. */
    override val canPreviewVibration: Boolean = false
    override fun previewVibration(timings: List<Long>) = Unit

    /** The share sheet is its own feedback, so there is no "Saved to" path to report. */
    override fun saveScreenshot(shot: Screenshot): String? = if (IosFiles.shareScreenshot(shot)) "" else null

    override fun openBluetoothSettings() = openAppSettings()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    override val messages: Flow<String> = _messages.asSharedFlow()

    /** iOS has no toasts; the app shows these in its snackbar. */
    override fun showMessage(text: String) { _messages.tryEmit(text) }
    override suspend fun shareLogs() = graph.logs.share()
}

/** Where the sign-in sheet shows: the app's window. */
private class SignInAnchor : NSObject(), ASWebAuthenticationPresentationContextProvidingProtocol {
    override fun presentationAnchorForWebAuthenticationSession(session: ASWebAuthenticationSession): UIWindow =
        UIApplication.sharedApplication.keyWindow ?: UIWindow()
}

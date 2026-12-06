package com.lazydevs.gravel.ui.notificationapps

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Quickreply
import androidx.compose.material3.Card
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.res.*
import com.lazydevs.gravel.notifications.NotificationPrefs
import com.lazydevs.gravel.notifications.NotificationSettings
import com.lazydevs.gravel.ui.components.GravelTopBar
import com.lazydevs.gravel.ui.components.Hint
import com.lazydevs.gravel.ui.components.InsetDivider
import com.lazydevs.gravel.ui.components.NavRow
import com.lazydevs.gravel.ui.components.SwitchRow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class NotificationOptionsViewModel(private val settings: NotificationSettings) : ViewModel() {
    val prefs: StateFlow<NotificationPrefs> =
        settings.prefs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationPrefs())

    fun setMuteSounds(mute: Boolean) = settings.setMuteSoundsWhenConnected(mute)
    fun setSendImages(send: Boolean) = settings.setSendImages(send)
    fun setAndroidVibePatterns(use: Boolean) = settings.setAndroidVibePatterns(use)
    fun setNewAppsEnabled(enabled: Boolean) = settings.setNewAppsEnabled(enabled)
    fun setHideContentInLogs(hide: Boolean) = settings.setHideContentInLogs(hide)
}

/** The less common global notification switches, kept off the main list. */
@Composable
fun NotificationOptionsScreen(
    prefs: NotificationPrefs,
    onBack: () -> Unit,
    /** Null for the three below hides those rows (iOS, where Gravel does not read notifications). */
    onMuteSounds: ((Boolean) -> Unit)?,
    onSendImages: ((Boolean) -> Unit)?,
    onAndroidVibePatterns: ((Boolean) -> Unit)?,
    onNewAppsEnabled: (Boolean) -> Unit,
    onOpenQuickReplies: () -> Unit,
    onHideContentInLogs: (Boolean) -> Unit = {},
) {
    Scaffold(topBar = { GravelTopBar(stringResource(Res.string.notification_options_title), onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Card(Modifier.fillMaxWidth()) {
                Column {
                    if (onMuteSounds != null) SwitchRow(
                        headline = stringResource(Res.string.notification_options_mute_sounds),
                        supporting = stringResource(Res.string.notification_options_mute_sounds_hint),
                        checked = prefs.muteSoundsWhenConnected, onCheckedChange = onMuteSounds,
                    )
                    if (onSendImages != null) SwitchRow(
                        headline = stringResource(Res.string.notification_options_images),
                        supporting = stringResource(Res.string.notification_options_images_hint),
                        checked = prefs.sendImages, onCheckedChange = onSendImages,
                    )
                    if (onAndroidVibePatterns != null) SwitchRow(
                        headline = stringResource(Res.string.notification_options_android_vibes),
                        supporting = stringResource(Res.string.notification_options_android_vibes_hint),
                        checked = prefs.androidVibePatterns, onCheckedChange = onAndroidVibePatterns,
                    )
                    SwitchRow(
                        headline = stringResource(Res.string.notification_options_new_apps),
                        supporting = stringResource(Res.string.notification_options_new_apps_hint),
                        checked = prefs.newAppsEnabled, onCheckedChange = onNewAppsEnabled,
                    )
                    SwitchRow(
                        headline = stringResource(Res.string.notification_options_hide_logs),
                        supporting = stringResource(Res.string.notification_options_hide_logs_hint),
                        checked = prefs.hideContentInLogs, onCheckedChange = onHideContentInLogs,
                    )
                    InsetDivider()
                    NavRow(
                        stringResource(Res.string.quick_replies_title), onOpenQuickReplies, icon = Icons.Outlined.Quickreply,
                        supporting = pluralStringResource(Res.plurals.quick_replies_count, prefs.quickReplies.size, prefs.quickReplies.size),
                    )
                }
            }
            Hint(stringResource(Res.string.notification_options_hint), Modifier.padding(top = 12.dp))
        }
    }
}

package com.lazydevs.gravel.settings

import io.rebble.libpebblecommon.connection.LibPebble
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Phone-side behaviour that libpebble3 keeps in its config: calls, music and app ordering. */
data class PhonePrefs(
    /** Silence the phone's ringer while a watch is connected. */
    val muteCallSoundsWhenConnected: Boolean = false,
    /** Answering from the watch switches the phone to speaker (unless a headset is in use). */
    val answerOnSpeaker: Boolean = false,
    /** Report music as paused so the music app never jumps to the top of the watch's list. */
    val musicAlwaysPaused: Boolean = false,
    /** Let the watch seek within a track when the player supports it. */
    val musicSeek: Boolean = true,
    /** Order watchfaces on the watch by most recently used. */
    val facesByLastUsed: Boolean = false,
    /** Fetch new versions of installed apps as soon as the store lists them. */
    val preloadAppUpdates: Boolean = true,
    /** Only pre-download app updates on Wi-Fi. */
    val appUpdatesWifiOnly: Boolean = true,
)

interface PhoneSettings {
    val prefs: Flow<PhonePrefs>
    fun update(change: (PhonePrefs) -> PhonePrefs)
}

class LibPebblePhoneSettings(private val libPebble: LibPebble) : PhoneSettings {
    override val prefs: Flow<PhonePrefs> = libPebble.config.map {
        PhonePrefs(
            muteCallSoundsWhenConnected = it.notificationConfig.mutePhoneCallSoundsWhenConnected,
            answerOnSpeaker = it.notificationConfig.answerCallsFromWatchOnSpeaker,
            musicAlwaysPaused = it.watchConfig.alwaysSendMusicPaused,
            musicSeek = it.watchConfig.musicSeekWhenAvailable,
            facesByLastUsed = it.watchConfig.orderWatchfacesByLastUsed,
            preloadAppUpdates = it.watchConfig.proactivelyDownloadAppUpdates,
            appUpdatesWifiOnly = it.watchConfig.appUpdateDownloadWifiOnly,
        )
    }

    override fun update(change: (PhonePrefs) -> PhonePrefs) {
        val config = libPebble.config.value
        val current = PhonePrefs(
            muteCallSoundsWhenConnected = config.notificationConfig.mutePhoneCallSoundsWhenConnected,
            answerOnSpeaker = config.notificationConfig.answerCallsFromWatchOnSpeaker,
            musicAlwaysPaused = config.watchConfig.alwaysSendMusicPaused,
            musicSeek = config.watchConfig.musicSeekWhenAvailable,
            facesByLastUsed = config.watchConfig.orderWatchfacesByLastUsed,
            preloadAppUpdates = config.watchConfig.proactivelyDownloadAppUpdates,
            appUpdatesWifiOnly = config.watchConfig.appUpdateDownloadWifiOnly,
        )
        val next = change(current)
        libPebble.updateConfig(
            config.copy(
                notificationConfig = config.notificationConfig.copy(
                    mutePhoneCallSoundsWhenConnected = next.muteCallSoundsWhenConnected,
                    answerCallsFromWatchOnSpeaker = next.answerOnSpeaker,
                ),
                watchConfig = config.watchConfig.copy(
                    alwaysSendMusicPaused = next.musicAlwaysPaused,
                    musicSeekWhenAvailable = next.musicSeek,
                    orderWatchfacesByLastUsed = next.facesByLastUsed,
                    proactivelyDownloadAppUpdates = next.preloadAppUpdates,
                    appUpdateDownloadWifiOnly = next.appUpdatesWifiOnly,
                ),
            ),
        )
    }
}

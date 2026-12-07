package com.lazydevs.agate.core

import io.rebble.libpebblecommon.BleConfig
import io.rebble.libpebblecommon.LibPebbleConfig
import io.rebble.libpebblecommon.connection.AppContext
import io.rebble.libpebblecommon.voice.TranscriptionProvider

/**
 * The Bluetooth settings Agate needs on iOS:
 * - Read the watch's own data channel, as Android does. libpebble3 defaults iOS to hosting the
 *   channel on the phone, which the watch fails to reopen after the app restarts.
 * - Opt into CoreBluetooth state restoration, so iOS relaunches Agate for the watch after it
 *   ended the app in the background.
 */
fun BleConfig.forAgateIos(): BleConfig = copy(useReversedPpogV2 = true, centralStateRestoration = true)

/** iOS entry point without dictation (the Swift-facing [AgateIos]). */
fun createAgateConnection(): AgateConnection =
    AgateConnection(AppContext(), defaultConfig = LibPebbleConfig().let { it.copy(bleConfig = it.bleConfig.forAgateIos()) })

/** iOS entry point. (On iOS, libpebble3's AppContext is stateless.) */
fun createAgateConnection(transcription: TranscriptionProvider): AgateConnection =
    AgateConnection(
        AppContext(),
        transcription = transcription,
        defaultConfig = LibPebbleConfig().let { it.copy(bleConfig = it.bleConfig.forAgateIos()) },
    )

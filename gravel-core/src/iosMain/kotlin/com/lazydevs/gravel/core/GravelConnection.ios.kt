package com.lazydevs.gravel.core

import io.rebble.libpebblecommon.BleConfig
import io.rebble.libpebblecommon.LibPebbleConfig
import io.rebble.libpebblecommon.connection.AppContext

/**
 * The Bluetooth settings Gravel needs on iOS:
 * - Read the watch's own data channel, as Android does. libpebble3 defaults iOS to hosting the
 *   channel on the phone, which the watch fails to reopen after the app restarts.
 * - Opt into CoreBluetooth state restoration, so iOS relaunches Gravel for the watch after it
 *   ended the app in the background.
 */
fun BleConfig.forGravelIos(): BleConfig = copy(useReversedPpogV2 = true, centralStateRestoration = true)

/** iOS entry point. (On iOS, libpebble3's AppContext is stateless.) */
fun createGravelConnection(): GravelConnection =
    GravelConnection(AppContext(), defaultConfig = LibPebbleConfig().let { it.copy(bleConfig = it.bleConfig.forGravelIos()) })

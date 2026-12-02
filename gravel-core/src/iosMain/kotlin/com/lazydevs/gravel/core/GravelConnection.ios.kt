package com.lazydevs.gravel.core

import io.rebble.libpebblecommon.connection.AppContext

/** iOS entry point. (On iOS, libpebble3's AppContext is stateless.) */
fun createGravelConnection(): GravelConnection = GravelConnection(AppContext())

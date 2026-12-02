package com.lazydevs.gravel.core

import android.content.Context
import io.rebble.libpebblecommon.connection.AppContext

/** Android entry point: libpebble3's AppContext must wrap the Application. */
fun GravelConnection(context: Context): GravelConnection =
    GravelConnection(AppContext(context.applicationContext))

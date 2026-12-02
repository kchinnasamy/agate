package com.lazydevs.gravel

import android.app.Application
import android.content.Context
import com.lazydevs.gravel.core.GravelConnection

class GravelApp : Application() {
    lateinit var connection: GravelConnection
        private set

    override fun onCreate() {
        super.onCreate()
        connection = GravelConnection(this)
        connection.init()
    }
}

val Context.gravelConnection: GravelConnection
    get() = (applicationContext as GravelApp).connection

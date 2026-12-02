package com.lazydevs.gravel

import android.app.Application
import android.content.Context
import co.touchlab.kermit.Logger
import com.lazydevs.gravel.di.AppGraph

class GravelApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
        // Capture libpebble3's logs to a rolling file before anything logs (for 'Export logs').
        Logger.addLogWriter(graph.fileLogWriter)
        graph.connection.init()
    }
}

/** Process-wide object graph, reachable from any Context (Activities and Services both need it). */
val Context.appGraph: AppGraph
    get() = (applicationContext as GravelApp).graph

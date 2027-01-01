package com.lazydevs.agate

import android.app.Application
import android.content.Context
import co.touchlab.kermit.Logger
import com.lazydevs.agate.di.AppGraph
import com.lazydevs.agate.plugins.registerAgatePlugins
import kotlinx.coroutines.flow.map

class AgateApp : Application() {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
        // Capture libpebble3's logs to a rolling file before anything logs (for 'Export logs').
        Logger.addLogWriter(graph.fileLogWriter)
        // Listening before the connection starts, so no battery record arrives unheard.
        graph.batteryHistory
        graph.connection.init()
        // Plugins watchfaces expect from the phone app (complications, weather).
        registerAgatePlugins(graph.connection.lib, graph.weatherRepository.state.map { it.fahrenheit })
    }
}

/** Process-wide object graph, reachable from any Context (Activities and Services both need it). */
val Context.appGraph: AppGraph
    get() = (applicationContext as AgateApp).graph

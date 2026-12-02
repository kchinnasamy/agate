package com.lazydevs.gravel.apps

import kotlinx.coroutines.flow.Flow
import java.io.File

enum class LockerAppKind { Watchface, Watchapp }

data class LockerAppRow(
    val id: String,
    val title: String,
    val developer: String,
    val version: String?,
    val kind: LockerAppKind,
    val sideloaded: Boolean,
    val system: Boolean,
    /** Has a settings page (static, or served by its PebbleKit JS via showConfiguration). */
    val configurable: Boolean = false,
)

sealed interface ConfigPage {
    data class Url(val url: String) : ConfigPage
    data class Unavailable(val reason: String) : ConfigPage
}

sealed interface InstallResult {
    data object Installed : InstallResult
    data class Failed(val reason: String) : InstallResult
}

/** Apps and watchfaces in the watch's locker, free of library types. */
interface LockerRepository {
    val apps: Flow<List<LockerAppRow>>

    suspend fun install(pbw: File): InstallResult
    suspend fun launch(id: String)
    suspend fun remove(id: String): Boolean

    /** Opens the app on the watch if needed and asks it for its settings page. */
    suspend fun configurationPage(id: String): ConfigPage

    /** Hands the page's result (the fragment of its pebblejs://close URL) back to the app's JS. */
    suspend fun configurationClosed(id: String, data: String)
}

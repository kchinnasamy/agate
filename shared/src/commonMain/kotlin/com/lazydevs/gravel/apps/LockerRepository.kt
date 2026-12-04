package com.lazydevs.gravel.apps

import kotlinx.coroutines.flow.Flow
import kotlinx.io.files.Path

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
    /** Position among apps of the same kind on the watch. */
    val order: Int = 0,
)

/** One permission a sideloaded app asks for; [required] when the developer marked it so. */
data class PermissionAsk(val key: String, val reason: String?, val required: Boolean, val preGranted: Boolean)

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

    suspend fun install(pbw: Path, granted: Map<String, Boolean> = emptyMap()): InstallResult

    /** Permissions to confirm before installing; empty when the app asks for none. */
    suspend fun review(pbw: Path): List<PermissionAsk>
    suspend fun launch(id: String)
    suspend fun remove(id: String): Boolean

    /** Moves the app to [order] among apps of its kind; neighbours shift to make room. */
    suspend fun setOrder(id: String, order: Int)

    /** Opens the app on the watch if needed and asks it for its settings page. */
    suspend fun configurationPage(id: String): ConfigPage

    /** Hands the page's result (the fragment of its pebblejs://close URL) back to the app's JS. */
    suspend fun configurationClosed(id: String, data: String)
}

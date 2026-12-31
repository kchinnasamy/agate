package com.lazydevs.agate.apps

import kotlinx.coroutines.flow.Flow
import kotlinx.io.files.Path

enum class LockerAppKind {
    Watchface,
    Watchapp,
    /** A pbw that only carries a phone-side plugin; it never goes to the watch. */
    Plugin,
}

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

/** Where an installed app stands on one permission. */
enum class PermissionState {
    Allowed,
    Denied,
    /** Not answered, and the policy lets the app have it. */
    AllowedByDefault,
    /** Not answered, and the app gets it only once the user allows it. */
    Waiting,
}

/** One permission an installed app declared or has used, with [key] as libpebble3 stores it. */
data class AppPermission(val key: String, val reason: String?, val required: Boolean, val state: PermissionState)

/** Permissions an installed app has asked for and is waiting on the user to answer. */
data class PermissionRequest(val appId: String, val title: String, val asks: List<PermissionAsk>)

/** A script behind a settings page that the page can message (an app's PebbleKit JS, or its plugin). */
interface ConfigScript {
    val name: String

    /** What the script sends the page unprompted. */
    val pushes: Flow<String>

    /** Keeps a script that otherwise runs per request alive while the page is open. */
    suspend fun open() {}
    suspend fun close() {}

    /** The script's reply to [json], or null when it did not answer. */
    suspend fun send(json: String): String?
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

    /** Apps waiting on the user to allow or deny permissions they asked for. */
    val permissionRequests: Flow<List<PermissionRequest>>

    /** Every permission [id] declared or has used; null until its pbw has been read. */
    fun permissions(id: String): Flow<List<AppPermission>?>

    /** Saves the user's answers; true allows a permission, false denies it. */
    suspend fun decidePermissions(id: String, decisions: Map<String, Boolean>)

    /** The scripts the app's settings page can message, by id ("pkjs", "plugin"); changes as they start and stop. */
    fun configScripts(id: String, title: String): Flow<Map<String, ConfigScript>>
}

package com.lazydevs.agate.apps

import com.lazydevs.agate.core.AgateConnection
import io.rebble.libpebblecommon.connection.ConnectedPebbleDevice
import io.rebble.libpebblecommon.connection.LockerApi
import io.rebble.libpebblecommon.js.PKJSApp
import io.rebble.libpebblecommon.locker.AppType
import io.rebble.libpebblecommon.locker.LockerWrapper
import io.rebble.libpebblecommon.permissions.PermissionStatus
import io.rebble.libpebblecommon.plugin.ConfigMessageTarget
import kotlin.uuid.Uuid
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.files.Path

class LibPebbleLockerRepository(
    private val locker: LockerApi,
    private val connection: AgateConnection,
) : LockerRepository {

    override val apps: Flow<List<LockerAppRow>> = combine(
        locker.getLocker(AppType.Watchface, null, Int.MAX_VALUE),
        locker.getLocker(AppType.Watchapp, null, Int.MAX_VALUE),
        locker.getLocker(AppType.Plugin, null, Int.MAX_VALUE),
    ) { faces, apps, plugins ->
        // The plugin list also holds watchapps that carry a plugin, which the watchapp list has
        // already; a repeated id crashes the Apps screen's list.
        (faces + apps + plugins).map { it.toRow() }.distinctBy { it.id }
    }

    override val permissionRequests: Flow<List<PermissionRequest>> =
        combine(connection.lib.activePermissionRequests(), apps) { requests, rows ->
            val titles = rows.associate { it.id.lowercase() to it.title }
            requests.groupBy { it.appUuid }.map { (uuid, perms) ->
                val id = uuid.toString()
                PermissionRequest(
                    appId = id,
                    title = titles[id.lowercase()] ?: id,
                    asks = perms.map { PermissionAsk(it.permission, it.reason, it.required == true, preGranted = false) },
                )
            }
        }

    override fun permissions(id: String): Flow<List<AppPermission>?> =
        locker.appPermissionStatuses(Uuid.parse(id)).map { statuses ->
            statuses?.map { AppPermission(it.permission, it.reason, it.required == true, it.status.toState()) }?.sortedBy { it.key }
        }

    override suspend fun decidePermissions(id: String, decisions: Map<String, Boolean>) =
        connection.lib.setPermissionDecisions(Uuid.parse(id), decisions)

    override suspend fun install(pbw: Path, granted: Map<String, Boolean>): InstallResult = try {
        if (locker.sideloadApp(pbw, granted = granted)) InstallResult.Installed
        else InstallResult.Failed("libpebble3 rejected the file")
    } catch (e: Exception) {
        InstallResult.Failed(e.message ?: e::class.simpleName.orEmpty())
    }

    override suspend fun review(pbw: Path): List<PermissionAsk> {
        val review = runCatching { locker.reviewSideload(pbw) }.getOrNull() ?: return emptyList()
        return review.toReview.map { PermissionAsk(it, review.reasonFor(it), review.isRequired(it), preGranted = false) } +
            review.automatic.map { PermissionAsk(it, review.reasonFor(it), review.isRequired(it), preGranted = true) }
    }

    override suspend fun setOrder(id: String, order: Int) = locker.setAppOrder(Uuid.parse(id), order)

    override suspend fun launch(id: String) {
        connection.devices.first().filterIsInstance<ConnectedPebbleDevice>().firstOrNull()?.launchApp(Uuid.parse(id))
    }

    override suspend fun remove(id: String): Boolean = locker.removeApp(Uuid.parse(id))

    override suspend fun configurationPage(id: String): ConfigPage {
        val uuid = Uuid.parse(id)
        val watch = connection.devices.first().filterIsInstance<ConnectedPebbleDevice>().firstOrNull()
        locker.appConfigPageUrl(uuid)?.let { bundled ->
            // A page bundled in the pbw talks to the app's PebbleKit JS, which only runs while the
            // app is open on the watch; the page waits for its "ready". A plugin has nothing to open.
            val isPlugin = locker.getLockerApp(uuid).first()?.properties?.type == AppType.Plugin
            if (!isPlugin) watch?.launchApp(uuid)
            return ConfigPage.Url(bundled)
        }
        if (watch == null) return ConfigPage.Unavailable("No watch connected")
        // The PKJS session only exists while the app runs on the watch (same flow as microPebble).
        watch.launchApp(uuid)
        val session = withTimeoutOrNull(SESSION_TIMEOUT_MS) {
            watch.currentCompanionAppSessions
                .mapNotNull { sessions -> sessions.filterIsInstance<PKJSApp>().firstOrNull { it.uuid == uuid } }
                .first()
        } ?: return ConfigPage.Unavailable("The app did not start its JavaScript")
        repeat(URL_RETRIES) {
            session.requestConfigurationUrl()?.let { return ConfigPage.Url(it) }
            delay(1_000)
        }
        return ConfigPage.Unavailable("The app did not open a settings page")
    }

    override suspend fun configurationClosed(id: String, data: String) {
        val uuid = Uuid.parse(id)
        connection.devices.first().filterIsInstance<ConnectedPebbleDevice>().firstOrNull()
            ?.currentCompanionAppSessions?.value
            ?.filterIsInstance<PKJSApp>()?.firstOrNull { it.uuid == uuid }
            ?.triggerOnWebviewClosed(data)
    }

    override fun configScripts(id: String, title: String): Flow<Map<String, ConfigScript>> {
        val uuid = Uuid.parse(id)
        return connection.devices
            .map { devices -> devices.filterIsInstance<ConnectedPebbleDevice>() }
            .flatMapLatest { watches ->
                if (watches.isEmpty()) flowOf(null)
                else combine(watches.map { it.currentPKJSSession }) { sessions -> sessions.firstOrNull { it?.uuid == uuid } }
            }
            .distinctUntilChanged()
            .map { pkjs ->
                buildMap {
                    pkjs?.let { put(PKJS_SCRIPT, it.asConfigScript(title)) }
                    connection.lib.configMessageTarget(id)?.let { put(PLUGIN_SCRIPT, it.asConfigScript(title)) }
                }
            }
    }

    private companion object {
        const val PKJS_SCRIPT = "pkjs"
        const val PLUGIN_SCRIPT = "plugin"
        const val SESSION_TIMEOUT_MS = 10_000L
        const val URL_RETRIES = 10
    }
}

private fun LockerWrapper.toRow() = LockerAppRow(
    id = properties.id.toString(),
    title = properties.title,
    developer = properties.developerName,
    version = properties.version,
    kind = when (properties.type) {
        AppType.Watchface -> LockerAppKind.Watchface
        AppType.Watchapp -> LockerAppKind.Watchapp
        AppType.Plugin -> LockerAppKind.Plugin
    },
    sideloaded = (this as? LockerWrapper.NormalApp)?.sideloaded == true,
    system = this is LockerWrapper.SystemApp,
    configurable = (this as? LockerWrapper.NormalApp)?.configurable == true,
    order = properties.order,
)

private fun PermissionStatus.toState() = when (this) {
    PermissionStatus.Granted -> PermissionState.Allowed
    PermissionStatus.Denied -> PermissionState.Denied
    PermissionStatus.AllowedAutomatically -> PermissionState.AllowedByDefault
    PermissionStatus.Waiting -> PermissionState.Waiting
}

private fun ConfigMessageTarget.asConfigScript(title: String): ConfigScript = object : ConfigScript {
    override val name = title
    override val pushes: Flow<String> get() = configMessages
    override suspend fun open() = openConfigSession()
    override suspend fun close() = closeConfigSession()
    override suspend fun send(json: String) = onConfigMessage(json)
}

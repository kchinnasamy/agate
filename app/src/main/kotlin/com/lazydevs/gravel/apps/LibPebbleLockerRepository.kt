package com.lazydevs.gravel.apps

import com.lazydevs.gravel.core.GravelConnection
import io.rebble.libpebblecommon.connection.ConnectedPebbleDevice
import io.rebble.libpebblecommon.js.PKJSApp
import io.rebble.libpebblecommon.connection.LockerApi
import io.rebble.libpebblecommon.locker.AppType
import io.rebble.libpebblecommon.locker.LockerWrapper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.files.Path
import java.io.File
import kotlin.uuid.Uuid

class LibPebbleLockerRepository(
    private val locker: LockerApi,
    private val connection: GravelConnection,
) : LockerRepository {

    override val apps: Flow<List<LockerAppRow>> = combine(
        locker.getLocker(AppType.Watchface, null, Int.MAX_VALUE),
        locker.getLocker(AppType.Watchapp, null, Int.MAX_VALUE),
    ) { faces, apps -> (faces + apps).map { it.toRow() } }

    override suspend fun install(pbw: File, granted: Map<String, Boolean>): InstallResult = try {
        if (locker.sideloadApp(Path(pbw.absolutePath), granted = granted)) InstallResult.Installed
        else InstallResult.Failed("libpebble3 rejected the file")
    } catch (e: Exception) {
        InstallResult.Failed(e.message ?: e.javaClass.simpleName)
    }

    override suspend fun review(pbw: File): List<PermissionAsk> {
        val review = runCatching { locker.reviewSideload(Path(pbw.absolutePath)) }.getOrNull() ?: return emptyList()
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
        locker.appConfigPageUrl(uuid)?.let { return ConfigPage.Url(it) }
        val watch = connection.devices.first().filterIsInstance<ConnectedPebbleDevice>().firstOrNull()
            ?: return ConfigPage.Unavailable("No watch connected")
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

    private companion object {
        const val SESSION_TIMEOUT_MS = 10_000L
        const val URL_RETRIES = 10
    }
}

private fun LockerWrapper.toRow() = LockerAppRow(
    id = properties.id.toString(),
    title = properties.title,
    developer = properties.developerName,
    version = properties.version,
    kind = if (properties.type == AppType.Watchface) LockerAppKind.Watchface else LockerAppKind.Watchapp,
    sideloaded = (this as? LockerWrapper.NormalApp)?.sideloaded == true,
    system = this is LockerWrapper.SystemApp,
    configurable = (this as? LockerWrapper.NormalApp)?.configurable == true,
    order = properties.order,
)

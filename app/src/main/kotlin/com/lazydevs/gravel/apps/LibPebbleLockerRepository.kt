package com.lazydevs.gravel.apps

import com.lazydevs.gravel.core.GravelConnection
import io.rebble.libpebblecommon.connection.ConnectedPebbleDevice
import io.rebble.libpebblecommon.connection.LockerApi
import io.rebble.libpebblecommon.locker.AppType
import io.rebble.libpebblecommon.locker.LockerWrapper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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

    override suspend fun install(pbw: File): InstallResult = try {
        if (locker.sideloadApp(Path(pbw.absolutePath))) InstallResult.Installed
        else InstallResult.Failed("libpebble3 rejected the file")
    } catch (e: Exception) {
        InstallResult.Failed(e.message ?: e.javaClass.simpleName)
    }

    override suspend fun launch(id: String) {
        connection.devices.first().filterIsInstance<ConnectedPebbleDevice>().firstOrNull()?.launchApp(Uuid.parse(id))
    }

    override suspend fun remove(id: String): Boolean = locker.removeApp(Uuid.parse(id))
}

private fun LockerWrapper.toRow() = LockerAppRow(
    id = properties.id.toString(),
    title = properties.title,
    developer = properties.developerName,
    version = properties.version,
    kind = if (properties.type == AppType.Watchface) LockerAppKind.Watchface else LockerAppKind.Watchapp,
    sideloaded = (this as? LockerWrapper.NormalApp)?.sideloaded == true,
    system = this is LockerWrapper.SystemApp,
)

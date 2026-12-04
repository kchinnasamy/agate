package com.lazydevs.gravel.store

import com.lazydevs.gravel.apps.InstallResult
import com.lazydevs.gravel.apps.LockerAppKind
import com.lazydevs.gravel.apps.LockerRepository
import com.lazydevs.gravel.core.GravelConnection
import com.lazydevs.gravel.net.Http
import io.rebble.libpebblecommon.connection.KnownPebbleDevice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.io.files.Path

class DefaultStoreRepository(
    /** Where downloaded .pbw files are kept until installed. */
    private val cacheDir: Path,
    private val savedSource: () -> String?,
    private val saveSource: (String) -> Unit,
    private val connection: GravelConnection,
    private val locker: LockerRepository,
) : StoreRepository {
    override val sources: List<StoreSource> = StoreSource.ALL
    private val selected = MutableStateFlow(sources.firstOrNull { it.id == savedSource() } ?: StoreSource.CORE)
    override val source: Flow<StoreSource> = selected

    override fun selectSource(id: String) {
        sources.firstOrNull { it.id == id }?.let { selected.value = it; saveSource(id) }
    }

    /** The connected (or last known) watch's platform codename, so listings are filtered to what it can run. */
    override suspend fun watchPlatform(): String? = hardware()

    private suspend fun hardware(): String? =
        connection.devices.first().filterIsInstance<KnownPebbleDevice>().firstOrNull()?.watchType?.watchType?.codename

    override suspend fun home(kind: LockerAppKind): StoreHome {
        val src = selected.value
        return StoreApi.parseHome(Http.get(StoreApi.homeUrl(src, kind, hardware())), src)
    }

    override suspend fun page(url: String): StorePage = StoreApi.parsePage(Http.get(url))

    override suspend fun search(query: String, kind: LockerAppKind?): List<StoreApp> {
        val req = StoreApi.searchRequest(selected.value, query, kind, hardware())
        return StoreApi.parseSearch(Http.post(req.url, req.body, req.headers))
    }

    override suspend fun app(id: String): StoreApp? =
        StoreApi.parseAppById(Http.get(StoreApi.appUrl(selected.value, id, hardware())))

    override suspend fun appByUuid(uuid: String): StoreApp? {
        val hardware = hardware()
        for (source in listOf(selected.value) + sources.filter { it != selected.value }) {
            val found = runCatching { StoreApi.parseAppById(Http.get(StoreApi.appByUuidUrl(source, uuid, hardware))) }.getOrNull()
            if (found != null) return found
        }
        return null
    }

    override suspend fun install(app: StoreApp): InstallResult {
        val full = if (app.pbwUrl != null) app else (app(app.id) ?: return InstallResult.Failed("not found in store"))
        val url = full.pbwUrl ?: return InstallResult.Failed("no download available")
        val file = Path(Path(cacheDir, "store"), "${app.id}.pbw")
        return try {
            Http.download(url, file)
            locker.install(file)
        } catch (e: kotlinx.io.IOException) {
            InstallResult.Failed(e.message ?: "download failed")
        } finally {
            kotlinx.io.files.SystemFileSystem.delete(file, mustExist = false)
        }
    }
}

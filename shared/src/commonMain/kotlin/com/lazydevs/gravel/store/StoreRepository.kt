package com.lazydevs.gravel.store

import com.lazydevs.gravel.apps.InstallResult
import com.lazydevs.gravel.apps.LockerAppKind
import kotlinx.coroutines.flow.Flow

/** Browsing and installing from public app store feeds, free of Android and library types. */
interface StoreRepository {
    val sources: List<StoreSource>
    val source: Flow<StoreSource>
    fun selectSource(id: String)

    suspend fun home(kind: LockerAppKind): StoreHome
    suspend fun page(url: String): StorePage
    suspend fun search(query: String, kind: LockerAppKind?): List<StoreApp>
    suspend fun app(id: String): StoreApp?
    /** The store's entry for an installed app, tried across sources; null when no feed knows it. */
    suspend fun appByUuid(uuid: String): StoreApp?
    /** Platform codename of the paired watch (e.g. "gabbro"), or null when none is known. */
    suspend fun watchPlatform(): String?
    /** Downloads the app's .pbw and hands it to the locker. */
    suspend fun install(app: StoreApp): InstallResult
}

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
)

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
}

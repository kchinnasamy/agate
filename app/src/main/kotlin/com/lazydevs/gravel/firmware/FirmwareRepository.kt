package com.lazydevs.gravel.firmware

import kotlinx.coroutines.flow.Flow
import java.io.File

sealed interface FwStatus {
    data class Idle(val lastFailure: String?) : FwStatus
    data object Starting : FwStatus
    data class InProgress(val progress: Float) : FwStatus
    data object WaitingForReboot : FwStatus
    data class Failed(val error: String) : FwStatus
}

data class FirmwareState(
    val watchName: String? = null,
    val version: String? = null,
    /** The watch booted its recovery firmware (e.g. after a failed update). */
    val inRecovery: Boolean = false,
    val status: FwStatus = FwStatus.Idle(null),
) {
    val connected get() = watchName != null
}

/** Firmware state of the connected watch and sideloading from a .pbz, free of library types. */
interface FirmwareRepository {
    val state: Flow<FirmwareState>

    /** Starts the update; progress arrives through [state]. */
    suspend fun install(pbz: File)
}

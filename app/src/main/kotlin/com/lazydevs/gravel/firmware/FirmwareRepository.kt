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

/** Result of asking the update source about the connected watch. */
sealed interface UpdateCheck {
    data object Unknown : UpdateCheck
    data object Checking : UpdateCheck
    data object UpToDate : UpdateCheck
    data class Available(val version: String, val notes: String) : UpdateCheck
    data class Failed(val error: String) : UpdateCheck
}

data class FirmwareState(
    val watchName: String? = null,
    val version: String? = null,
    /** The watch booted its recovery firmware (e.g. after a failed update). */
    val inRecovery: Boolean = false,
    val status: FwStatus = FwStatus.Idle(null),
    val update: UpdateCheck = UpdateCheck.Unknown,
) {
    val connected get() = watchName != null
}

/** Firmware state of the connected watch, online updates and sideloading from a .pbz, free of library types. */
interface FirmwareRepository {
    val state: Flow<FirmwareState>

    /** Starts the update; progress arrives through [state]. */
    suspend fun install(pbz: File)

    /** Asks the update source again, bypassing its cache; the answer arrives through [state]. */
    suspend fun checkForUpdate()

    /** Downloads and installs the update currently reported as [UpdateCheck.Available]. */
    suspend fun installUpdate()
}

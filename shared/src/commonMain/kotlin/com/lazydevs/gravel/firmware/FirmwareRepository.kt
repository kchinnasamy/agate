package com.lazydevs.gravel.firmware

import kotlinx.coroutines.flow.Flow
import kotlinx.io.files.Path

sealed interface FwStatus {
    data class Idle(val lastFailure: String?) : FwStatus
    /** Preparing the install; while fetching an online update [downloadUrl] is set and [downloadProgress] is 0..1 once the size is known. */
    data class Starting(val downloadUrl: String? = null, val downloadProgress: Float? = null) : FwStatus
    data class InProgress(val progress: Float) : FwStatus
    data object WaitingForReboot : FwStatus
    data class Failed(val error: String) : FwStatus
}

/** Result of asking the update source about the connected watch. */
sealed interface UpdateCheck {
    data object Unknown : UpdateCheck
    data object Checking : UpdateCheck
    data object UpToDate : UpdateCheck
    data class Available(val version: String, val notes: String, val url: String = "") : UpdateCheck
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
    suspend fun install(pbz: Path)

    /** Asks the update source again, bypassing its cache; the answer arrives through [state]. */
    suspend fun checkForUpdate()

    /** Downloads and installs the update currently reported as [UpdateCheck.Available]. */
    suspend fun installUpdate()
}

package com.lazydevs.gravel.firmware

import com.lazydevs.gravel.core.GravelConnection
import io.rebble.libpebblecommon.connection.CommonConnectedDevice
import io.rebble.libpebblecommon.connection.ConnectedPebbleDeviceInRecovery
import io.rebble.libpebblecommon.connection.FirmwareUpdateCheckResult
import io.rebble.libpebblecommon.connection.FirmwareUpdateCheckState
import io.rebble.libpebblecommon.connection.endpointmanager.FirmwareUpdateTrigger
import io.rebble.libpebblecommon.connection.endpointmanager.FirmwareUpdater.FirmwareUpdateStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.io.files.Path
import java.io.File

class LibPebbleFirmwareRepository(private val connection: GravelConnection) : FirmwareRepository {

    override val state: Flow<FirmwareState> = connection.devices.flatMapLatest { devices ->
        val watch = devices.filterIsInstance<CommonConnectedDevice>().firstOrNull()
            ?: return@flatMapLatest flowOf(FirmwareState())
        val base = FirmwareState(
            watchName = watch.displayName(),
            version = watch.watchInfo.runningFwVersion.stringVersion,
            inRecovery = watch is ConnectedPebbleDeviceInRecovery,
            update = watch.firmwareUpdateAvailable.toCheck(),
        )
        when (val s = watch.firmwareUpdateState) {
            is FirmwareUpdateStatus.InProgress -> s.progress.map { base.copy(status = FwStatus.InProgress(it)) }
            is FirmwareUpdateStatus.WaitingToStart -> s.downloadProgress.map { base.copy(status = FwStatus.Starting(s.update.downloadUrl(), it)) }
            else -> flowOf(base.copy(status = s.toStatus()))
        }
    }

    override suspend fun install(pbz: File) {
        connectedWatch()?.sideloadFirmware(Path(pbz.absolutePath), FirmwareUpdateTrigger.Sideload)
    }

    override suspend fun checkForUpdate() {
        connectedWatch()?.checkforFirmwareUpdate(force = true)
    }

    override suspend fun installUpdate() {
        val watch = connectedWatch() ?: return
        val found = watch.firmwareUpdateAvailable.result as? FirmwareUpdateCheckResult.FoundUpdate ?: return
        watch.updateFirmware(found, FirmwareUpdateTrigger.Ui)
    }

    private suspend fun connectedWatch(): CommonConnectedDevice? =
        connection.devices.first().filterIsInstance<CommonConnectedDevice>().firstOrNull()
}

private fun FirmwareUpdateStatus.toStatus(): FwStatus = when (this) {
    is FirmwareUpdateStatus.NotInProgress.Idle -> FwStatus.Idle(lastFailure?.let { it.message ?: it.javaClass.simpleName })
    is FirmwareUpdateStatus.NotInProgress.ErrorStarting -> FwStatus.Failed(error.toString())
    is FirmwareUpdateStatus.WaitingToStart -> FwStatus.Starting(update.downloadUrl(), downloadProgress.value)
    is FirmwareUpdateStatus.InProgress -> FwStatus.InProgress(progress.value)
    is FirmwareUpdateStatus.WaitingForReboot -> FwStatus.WaitingForReboot
}

private fun FirmwareUpdateCheckState.toCheck(): UpdateCheck = when {
    checkingForUpdates -> UpdateCheck.Checking
    else -> when (val r = result) {
        null -> UpdateCheck.Unknown
        is FirmwareUpdateCheckResult.FoundNoUpdate -> UpdateCheck.UpToDate
        is FirmwareUpdateCheckResult.FoundUpdate -> UpdateCheck.Available(r.version.stringVersion, r.notes, r.url)
        is FirmwareUpdateCheckResult.UpdateCheckFailed -> UpdateCheck.Failed(r.error)
    }
}

/** A sideloaded .pbz carries no URL; only an online update is downloaded. */
private fun FirmwareUpdateCheckResult.FoundUpdate.downloadUrl(): String? = url.takeIf { it.startsWith("http") }

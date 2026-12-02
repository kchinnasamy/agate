package com.lazydevs.gravel.firmware

import com.lazydevs.gravel.core.GravelConnection
import io.rebble.libpebblecommon.connection.CommonConnectedDevice
import io.rebble.libpebblecommon.connection.ConnectedPebbleDeviceInRecovery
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
        )
        when (val s = watch.firmwareUpdateState) {
            is FirmwareUpdateStatus.InProgress -> s.progress.map { base.copy(status = FwStatus.InProgress(it)) }
            else -> flowOf(base.copy(status = s.toStatus()))
        }
    }

    override suspend fun install(pbz: File) {
        val watch = connection.devices.first().filterIsInstance<CommonConnectedDevice>().firstOrNull() ?: return
        watch.sideloadFirmware(Path(pbz.absolutePath), FirmwareUpdateTrigger.Sideload)
    }
}

private fun FirmwareUpdateStatus.toStatus(): FwStatus = when (this) {
    is FirmwareUpdateStatus.NotInProgress.Idle -> FwStatus.Idle(lastFailure?.let { it.message ?: it.javaClass.simpleName })
    is FirmwareUpdateStatus.NotInProgress.ErrorStarting -> FwStatus.Failed(error.toString())
    is FirmwareUpdateStatus.WaitingToStart -> FwStatus.Starting
    is FirmwareUpdateStatus.InProgress -> FwStatus.InProgress(progress.value)
    is FirmwareUpdateStatus.WaitingForReboot -> FwStatus.WaitingForReboot
}

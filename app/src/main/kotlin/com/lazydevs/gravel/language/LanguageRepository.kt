package com.lazydevs.gravel.language

import com.lazydevs.gravel.core.GravelConnection
import io.rebble.libpebblecommon.connection.ConnectedPebbleDevice
import io.rebble.libpebblecommon.connection.endpointmanager.LanguagePackInstallState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.io.files.Path
import java.io.File

data class LanguagePackRow(val slot: Int, val locale: String, val name: String, val version: Int, val active: Boolean)

sealed interface LanguageInstall {
    data object Idle : LanguageInstall
    data class Installing(val progress: Float, val name: String) : LanguageInstall
    data class Failed(val error: String) : LanguageInstall
}

data class LanguageState(
    val connected: Boolean = false,
    val activeLocale: String? = null,
    val install: LanguageInstall = LanguageInstall.Idle,
)

/** Language packs on the connected watch, free of library types. */
interface LanguageRepository {
    val state: Flow<LanguageState>
    /** Packs stored on the watch; empty when disconnected. */
    suspend fun packs(): List<LanguagePackRow>
    suspend fun activate(slot: Int?): Boolean
    suspend fun remove(slot: Int): Boolean
    /** Starts installing a .pbl; progress arrives through [state]. */
    suspend fun install(pbl: File)
}

class LibPebbleLanguageRepository(private val connection: GravelConnection) : LanguageRepository {

    override val state: Flow<LanguageState> = connection.devices.flatMapLatest { devices ->
        val watch = devices.filterIsInstance<ConnectedPebbleDevice>().firstOrNull() ?: return@flatMapLatest flowOf(LanguageState())
        val base = LanguageState(connected = true, activeLocale = watch.installedLanguagePack?.isoLocal)
        when (val s = watch.languagePackInstallState) {
            is LanguagePackInstallState.Installing -> s.progress.map { base.copy(install = LanguageInstall.Installing(it, s.language)) }
            is LanguagePackInstallState.Downloading -> flowOf(base.copy(install = LanguageInstall.Installing(0f, s.language)))
            is LanguagePackInstallState.Idle -> flowOf(base.copy(activeLocale = s.activeLanguage ?: base.activeLocale))
            else -> flowOf(base.copy(install = LanguageInstall.Failed(s.toString())))
        }
    }

    override suspend fun packs(): List<LanguagePackRow> =
        watch()?.listLanguagePacks()?.map { LanguagePackRow(it.slot, it.locale, it.name, it.version, it.isActive) } ?: emptyList()

    override suspend fun activate(slot: Int?): Boolean {
        val watch = watch() ?: return false
        val pack = slot?.let { s -> watch.listLanguagePacks().firstOrNull { it.slot == s } }
        return watch.setActiveLanguage(pack)
    }

    override suspend fun remove(slot: Int): Boolean {
        val watch = watch() ?: return false
        val pack = watch.listLanguagePacks().firstOrNull { it.slot == slot } ?: return false
        return watch.removeLanguagePack(pack)
    }

    override suspend fun install(pbl: File) {
        watch()?.installLanguagePack(Path(pbl.absolutePath), pbl.nameWithoutExtension)
    }

    private suspend fun watch(): ConnectedPebbleDevice? =
        connection.devices.first().filterIsInstance<ConnectedPebbleDevice>().firstOrNull()
}

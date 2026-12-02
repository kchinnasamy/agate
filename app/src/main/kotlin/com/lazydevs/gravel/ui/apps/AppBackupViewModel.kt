package com.lazydevs.gravel.ui.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.apps.AppListBackup
import com.lazydevs.gravel.apps.InstallResult
import com.lazydevs.gravel.apps.LockerRepository
import com.lazydevs.gravel.store.StoreRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Progress of a restore: how many of the list were installed, skipped (already there) or not found. */
data class RestoreState(
    val running: Boolean = false,
    val total: Int = 0,
    val installed: Int = 0,
    val skipped: Int = 0,
    val missing: Int = 0,
    /** The file was not a Gravel app list. */
    val invalid: Boolean = false,
) {
    val finished get() = !running && total > 0
}

class AppBackupViewModel(private val locker: LockerRepository, private val store: StoreRepository) : ViewModel() {
    private val _restore = MutableStateFlow(RestoreState())
    val restore: StateFlow<RestoreState> = _restore

    suspend fun exportJson(): String = AppListBackup.export(locker.apps.first())

    fun restore(json: String) {
        if (_restore.value.running) return
        val entries = AppListBackup.parse(json)
        if (entries == null) { _restore.value = RestoreState(invalid = true); return }
        viewModelScope.launch {
            val present = locker.apps.first().map { it.id }.toSet()
            var state = RestoreState(running = true, total = entries.size)
            _restore.value = state
            for (entry in entries) {
                state = when {
                    entry.uuid in present -> state.copy(skipped = state.skipped + 1)
                    else -> {
                        val app = runCatching { store.appByUuid(entry.uuid) }.getOrNull()
                        if (app != null && store.install(app) == InstallResult.Installed) state.copy(installed = state.installed + 1)
                        else state.copy(missing = state.missing + 1)
                    }
                }
                _restore.value = state
            }
            _restore.value = state.copy(running = false)
        }
    }

    fun clear() { _restore.value = RestoreState() }
}

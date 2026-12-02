package com.lazydevs.gravel.ui.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.apps.InstallResult
import com.lazydevs.gravel.apps.LockerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class AppsViewModel(
    private val repository: LockerRepository,
    private val strings: Strings,
) : ViewModel() {

    /** Host-provided texts so this stays free of Android resources (and testable). */
    data class Strings(
        val installed: (String) -> String,
        val installFailed: (String) -> String,
        val removed: (String) -> String,
        val removeFailed: (String) -> String,
        val unreadable: () -> String,
    )

    private val installing = MutableStateFlow<String?>(null)
    private val message = MutableStateFlow<String?>(null)

    val state: StateFlow<AppsState> = combine(repository.apps, installing, message) { apps, inst, msg ->
        AppsState(loading = false, apps = apps, installing = inst, message = msg)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppsState())

    fun install(pbw: File) = installFrom { pbw }

    /**
     * Resolve the file (e.g. copy a content URI into the cache) and install it. Runs in the
     * view-model scope so it survives the UI consuming the pending intent that triggered it.
     */
    fun installFrom(source: suspend () -> File?) {
        viewModelScope.launch {
            installing.value = "…"
            val pbw = source()
            if (pbw == null) {
                message.value = strings.unreadable()
                installing.value = null
                return@launch
            }
            installing.value = pbw.name
            message.value = when (val r = repository.install(pbw)) {
                InstallResult.Installed -> strings.installed(pbw.name)
                is InstallResult.Failed -> strings.installFailed(r.reason)
            }
            installing.value = null
        }
    }

    fun launch(id: String) {
        viewModelScope.launch { repository.launch(id) }
    }

    fun remove(id: String, title: String) {
        viewModelScope.launch {
            message.value = if (repository.remove(id)) strings.removed(title) else strings.removeFailed(title)
        }
    }

    fun messageShown() {
        message.value = null
    }
}

package com.lazydevs.gravel.ui.store

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.apps.InstallResult
import com.lazydevs.gravel.apps.LockerRepository
import com.lazydevs.gravel.store.StoreApp
import com.lazydevs.gravel.store.StoreRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class InstallPhase { Idle, Installing, Installed, Failed }

data class StoreAppState(
    val app: StoreApp? = null,
    val loading: Boolean = true,
    val notFound: Boolean = false,
    /** False when the store says the paired watch's platform is not supported. */
    val compatible: Boolean = true,
    val phase: InstallPhase = InstallPhase.Idle,
    val message: String? = null,
)

class StoreAppViewModel(
    private val repository: StoreRepository,
    locker: LockerRepository,
    private val appId: String,
) : ViewModel() {
    private val app = MutableStateFlow<StoreApp?>(null)
    private val loading = MutableStateFlow(true)
    private val compatible = MutableStateFlow(true)
    private val phase = MutableStateFlow(InstallPhase.Idle)
    private val message = MutableStateFlow<String?>(null)

    val state: StateFlow<StoreAppState> = combine(app, loading, compatible, phase, message, locker.apps) { values ->
        @Suppress("UNCHECKED_CAST")
        val a = values[0] as StoreApp?
        val l = values[1] as Boolean
        val c = values[2] as Boolean
        val p = values[3] as InstallPhase
        val m = values[4] as String?
        val installedIds = (values[5] as List<com.lazydevs.gravel.apps.LockerAppRow>).map { it.id.lowercase() }.toSet()
        val installed = a != null && a.uuid.lowercase() in installedIds
        StoreAppState(
            app = a, loading = l, notFound = !l && a == null, compatible = c,
            phase = if (installed && p != InstallPhase.Installing) InstallPhase.Installed else p, message = m,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StoreAppState())

    init {
        viewModelScope.launch {
            try {
                val a = repository.app(appId)
                app.value = a
                val platform = repository.watchPlatform()
                compatible.value = a == null || platform == null || a.platforms.isEmpty() || platform in a.platforms
            } catch (e: Exception) {
                message.value = e.message
            } finally {
                loading.value = false
            }
        }
    }

    fun install() {
        val a = app.value ?: return
        if (phase.value == InstallPhase.Installing) return
        phase.value = InstallPhase.Installing
        viewModelScope.launch {
            when (val r = repository.install(a)) {
                InstallResult.Installed -> phase.value = InstallPhase.Installed
                is InstallResult.Failed -> { phase.value = InstallPhase.Failed; message.value = r.reason }
            }
        }
    }

    fun messageShown() { message.value = null }
}

package com.lazydevs.gravel.ui.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.health.HealthProfile
import com.lazydevs.gravel.health.HealthRepository
import com.lazydevs.gravel.health.HealthSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HealthUiState(
    val profile: HealthProfile? = null,
    val summary: HealthSummary = HealthSummary(),
    val connected: Boolean = false,
    val syncing: Boolean = false,
)

class HealthViewModel(private val repository: HealthRepository) : ViewModel() {
    private val syncing = MutableStateFlow(false)

    val state: StateFlow<HealthUiState> =
        combine(repository.profile, repository.summary, repository.connected, syncing) { profile, summary, connected, syncing ->
            HealthUiState(profile, summary, connected, syncing)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HealthUiState())

    fun sync() {
        if (syncing.value) return
        viewModelScope.launch {
            syncing.value = true
            try { repository.sync() } finally { syncing.value = false }
        }
    }

    /** Applies [change] to the current profile and saves it; the watch picks it up over BlobDB. */
    fun edit(change: (HealthProfile) -> HealthProfile) {
        val current = state.value.profile ?: return
        viewModelScope.launch { repository.updateProfile(change(current)) }
    }
}

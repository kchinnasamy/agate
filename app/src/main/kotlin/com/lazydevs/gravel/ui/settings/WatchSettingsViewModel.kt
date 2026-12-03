package com.lazydevs.gravel.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.settings.PrefRow
import com.lazydevs.gravel.settings.VibeOverrides
import com.lazydevs.gravel.settings.WatchSettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WatchSettingsState(
    val loading: Boolean = true,
    val prefs: List<PrefRow> = emptyList(),
    val vibes: VibeOverrides = VibeOverrides(emptyList(), null, null),
)

class WatchSettingsViewModel(private val repository: WatchSettingsRepository) : ViewModel() {

    val state: StateFlow<WatchSettingsState> = combine(repository.prefs, repository.vibes) { prefs, vibes ->
        WatchSettingsState(loading = false, prefs = prefs, vibes = vibes)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WatchSettingsState())

    fun setToggle(id: String, value: Boolean) = repository.setToggle(id, value)
    fun setChoice(id: String, code: Int) = repository.setChoice(id, code)
    fun setNumber(id: String, value: Long) = repository.setNumber(id, value)
    fun setColor(id: String, rgb: UInt) = repository.setColor(id, rgb)
    fun setNotificationVibe(pattern: String?) = repository.setNotificationVibe(pattern)
    fun setCalendarVibe(pattern: String?) = repository.setCalendarVibe(pattern)
    fun setShortcut(id: String, uuid: String?) = repository.setShortcut(id, uuid)
    fun setSchedule(id: String, fromHour: Int, fromMinute: Int, toHour: Int, toMinute: Int) =
        repository.setSchedule(id, fromHour, fromMinute, toHour, toMinute)
    fun resetToDefaults() { viewModelScope.launch { repository.resetToDefaults() } }
}

package com.lazydevs.gravel.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.settings.AlertPrefs
import com.lazydevs.gravel.settings.PrefRow
import kotlinx.coroutines.flow.flowOf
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
    val notifyFullCharge: Boolean = true,
)

class WatchSettingsViewModel(
    private val repository: WatchSettingsRepository,
    private val alerts: AlertPrefs? = null,
) : ViewModel() {

    val state: StateFlow<WatchSettingsState> = combine(
        repository.prefs, repository.vibes, alerts?.notifyFullCharge ?: flowOf(true),
    ) { prefs, vibes, fullCharge ->
        WatchSettingsState(loading = false, prefs = prefs, vibes = vibes, notifyFullCharge = fullCharge)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WatchSettingsState())

    fun setNotifyFullCharge(enabled: Boolean) { alerts?.setNotifyFullCharge(enabled) }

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

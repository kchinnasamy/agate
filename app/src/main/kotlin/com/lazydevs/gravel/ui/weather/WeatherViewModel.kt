package com.lazydevs.gravel.ui.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.weather.WeatherRepository
import com.lazydevs.gravel.weather.WeatherState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WeatherViewModel(private val repository: WeatherRepository) : ViewModel() {
    val state: StateFlow<WeatherState> =
        repository.state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeatherState())

    fun setEnabled(enabled: Boolean) {
        repository.setEnabled(enabled)
        if (enabled) refresh()
    }

    fun refresh() {
        viewModelScope.launch { repository.refresh() }
    }
}

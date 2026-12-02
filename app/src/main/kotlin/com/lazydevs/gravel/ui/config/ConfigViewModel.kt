package com.lazydevs.gravel.ui.config

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.apps.ConfigPage
import com.lazydevs.gravel.apps.LockerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** One app's settings page: fetch its URL, show it, hand the result back when it closes itself. */
class ConfigViewModel(
    private val appId: String,
    private val repository: LockerRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<ConfigState>(ConfigState.Loading)
    val state: StateFlow<ConfigState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.value = when (val page = repository.configurationPage(appId)) {
                is ConfigPage.Url -> ConfigState.Page(page.url)
                is ConfigPage.Unavailable -> ConfigState.Unavailable(page.reason)
            }
        }
    }

    /** The page navigated to pebblejs://close#data: deliver the data (if any) and finish. */
    fun pageClosed(data: String) {
        viewModelScope.launch {
            if (data.isNotBlank()) repository.configurationClosed(appId, data)
            _state.value = ConfigState.Done
        }
    }
}

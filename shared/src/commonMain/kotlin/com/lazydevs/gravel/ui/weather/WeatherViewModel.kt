package com.lazydevs.gravel.ui.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.weather.Nominatim
import com.lazydevs.gravel.weather.WeatherPlace
import com.lazydevs.gravel.weather.WeatherRepository
import com.lazydevs.gravel.weather.WeatherState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Results of the add-place search; [coordinates] is set when the query itself is a lat, lon pair. */
data class PlaceSearch(
    val query: String = "",
    val searching: Boolean = false,
    val results: List<WeatherPlace> = emptyList(),
    val coordinates: WeatherPlace? = null,
    val searched: Boolean = false,
)

class WeatherViewModel(private val repository: WeatherRepository) : ViewModel() {
    val state: StateFlow<WeatherState> =
        repository.state.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeatherState())

    private val _search = MutableStateFlow(PlaceSearch())
    val search: StateFlow<PlaceSearch> = _search.asStateFlow()
    private var searchJob: Job? = null

    fun setEnabled(enabled: Boolean) {
        repository.setEnabled(enabled)
        if (enabled) refresh()
    }

    fun refresh() {
        viewModelScope.launch { repository.refresh() }
    }

    fun setUseCurrentLocation(use: Boolean) {
        repository.setUseCurrentLocation(use)
        refresh()
    }

    fun setRefreshMinutes(minutes: Int) = repository.setRefreshMinutes(minutes)
    fun setAnswerBrokenApps(answer: Boolean) = repository.setAnswerBrokenApps(answer)

    fun removePlace(id: String) {
        repository.removePlace(id)
        refresh()
    }

    fun addPlace(place: WeatherPlace) {
        repository.addPlace(place)
        _search.value = PlaceSearch()
        refresh()
    }

    /** Typed coordinates are offered at once; anything else goes to the geocoder. */
    fun searchPlaces(query: String) {
        searchJob?.cancel()
        val coordinates = Nominatim.parseCoordinates(query)
        _search.value = PlaceSearch(query = query, coordinates = coordinates)
        if (query.isBlank() || coordinates != null) return
        _search.value = _search.value.copy(searching = true)
        searchJob = viewModelScope.launch {
            val results = repository.searchPlaces(query.trim())
            _search.value = _search.value.copy(searching = false, results = results, searched = true)
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _search.value = PlaceSearch()
    }
}

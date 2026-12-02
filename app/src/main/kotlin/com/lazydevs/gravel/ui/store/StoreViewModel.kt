package com.lazydevs.gravel.ui.store

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.apps.LockerAppKind
import com.lazydevs.gravel.store.StoreApp
import com.lazydevs.gravel.store.StoreCollection
import com.lazydevs.gravel.store.StoreRepository
import com.lazydevs.gravel.store.StoreSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StoreState(
    val sources: List<StoreSource> = emptyList(),
    val source: StoreSource? = null,
    val kind: LockerAppKind = LockerAppKind.Watchface,
    val query: String = "",
    val loading: Boolean = true,
    val collections: List<StoreCollection> = emptyList(),
    /** Null while not searching; empty list means no hits. */
    val results: List<StoreApp>? = null,
    val searching: Boolean = false,
    val error: Boolean = false,
)

class StoreViewModel(private val repository: StoreRepository) : ViewModel() {
    private val kind = MutableStateFlow(LockerAppKind.Watchface)
    private val query = MutableStateFlow("")
    private val home = MutableStateFlow<Pair<Boolean, List<StoreCollection>>>(true to emptyList())
    private val results = MutableStateFlow<List<StoreApp>?>(null)
    private val searching = MutableStateFlow(false)
    private val error = MutableStateFlow(false)

    val state: StateFlow<StoreState> = combine(
        combine(repository.source, kind, query) { s, k, q -> Triple(s, k, q) },
        home, results, searching, error,
    ) { (source, k, q), (loading, collections), r, busy, err ->
        StoreState(repository.sources, source, k, q, loading, collections, r, busy, err)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StoreState(sources = repository.sources))

    init {
        // Reload the shelves whenever the store or the type changes.
        combine(repository.source, kind) { s, k -> s.id to k }.distinctUntilChanged()
            .onEach { loadHome() }.launchIn(viewModelScope)
        // Search as you type, lightly debounced.
        combine(query.debounce(300), repository.source, kind) { q, _, _ -> q }
            .onEach { q -> if (q.isBlank()) results.value = null else runSearch(q) }
            .launchIn(viewModelScope)
    }

    fun setKind(k: LockerAppKind) { kind.value = k }
    fun setQuery(q: String) { query.value = q; if (q.isBlank()) results.value = null }
    fun selectSource(id: String) = repository.selectSource(id)
    fun retry() { viewModelScope.launch { loadHome() } }

    private suspend fun loadHome() {
        home.update { true to it.second }
        error.value = false
        try {
            home.value = false to repository.home(kind.value).collections
        } catch (e: Exception) {
            home.value = false to emptyList()
            error.value = true
        }
    }

    private suspend fun runSearch(q: String) {
        searching.value = true
        try {
            results.value = repository.search(q, kind.value)
        } catch (e: Exception) {
            results.value = emptyList()
        } finally {
            searching.value = false
        }
    }
}

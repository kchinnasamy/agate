package com.lazydevs.gravel.ui.store

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.store.StoreApp
import com.lazydevs.gravel.store.StoreRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class CollectionState(val apps: List<StoreApp> = emptyList(), val loading: Boolean = true, val hasMore: Boolean = false, val error: Boolean = false)

/** One shelf in full, loaded a page at a time as the user scrolls. */
class StoreCollectionViewModel(private val repository: StoreRepository, firstPageUrl: String) : ViewModel() {
    private val _state = MutableStateFlow(CollectionState())
    val state: StateFlow<CollectionState> = _state
    private var nextUrl: String? = firstPageUrl
    private var loading = false

    init { loadMore() }

    fun loadMore() {
        val url = nextUrl ?: return
        if (loading) return
        loading = true
        _state.value = _state.value.copy(loading = true, error = false)
        viewModelScope.launch {
            try {
                val page = repository.page(url)
                nextUrl = page.nextUrl?.takeIf { page.apps.isNotEmpty() }
                _state.value = CollectionState(_state.value.apps + page.apps, loading = false, hasMore = nextUrl != null)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = true)
            } finally {
                loading = false
            }
        }
    }
}

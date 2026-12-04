package com.lazydevs.gravel.ui.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.contacts.ContactMute
import com.lazydevs.gravel.contacts.ContactRow
import com.lazydevs.gravel.contacts.ContactsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ContactsState(
    val granted: Boolean = true,
    val query: String = "",
    val onlyNotified: Boolean = false,
    val loading: Boolean = true,
    val contacts: List<ContactRow> = emptyList(),
    val vibePatterns: List<String> = emptyList(),
)

class ContactsViewModel(private val repository: ContactsRepository) : ViewModel() {
    private val query = MutableStateFlow("")
    private val onlyNotified = MutableStateFlow(false)
    private val loading = MutableStateFlow(true)
    private val contacts = MutableStateFlow<List<ContactRow>>(emptyList())
    private val reload = MutableStateFlow(0)

    val state: StateFlow<ContactsState> = combine(query, onlyNotified, loading, contacts, repository.vibePatterns) { q, notified, busy, list, patterns ->
        ContactsState(granted = repository.isGranted, query = q, onlyNotified = notified, loading = busy, contacts = list, vibePatterns = patterns)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ContactsState(granted = repository.isGranted))

    init {
        viewModelScope.launch {
            combine(query, onlyNotified, reload) { q, n, _ -> q to n }.debounce(150).collect { (q, n) ->
                loading.value = true
                contacts.value = if (repository.isGranted) repository.contacts(q, n) else emptyList()
                loading.value = false
            }
        }
    }

    fun setQuery(text: String) { query.value = text }
    fun setOnlyNotified(value: Boolean) { onlyNotified.value = value }
    fun refresh() { reload.value++ }

    fun update(id: String, mute: ContactMute, vibePattern: String?) {
        repository.update(id, mute, vibePattern)
        // Optimistic: the list reloads shortly, but reflect the choice right away.
        contacts.value = contacts.value.map { if (it.id == id) it.copy(mute = mute, vibePattern = vibePattern) else it }
        refresh()
    }
}

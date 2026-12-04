package com.lazydevs.gravel.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lazydevs.gravel.notifications.NotificationSettings
import com.lazydevs.gravel.settings.WatchSettingsRepository
import com.lazydevs.gravel.ui.navigation.NotificationAppDetailRoute
import com.lazydevs.gravel.ui.navigation.WatchSettingsRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** The fixed catalogue plus whatever the watch and the notification list currently offer. */
class SearchViewModel(
    catalogue: List<SearchEntry>,
    watchSettings: WatchSettingsRepository,
    notifications: NotificationSettings,
    private val watchSettingsPath: String,
    private val notificationsPath: String,
) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val results: StateFlow<List<SearchEntry>> = combine(_query, watchSettings.prefs, notifications.apps) { q, prefs, apps ->
        val live = prefs.map { SearchEntry(it.name, watchSettingsPath, WatchSettingsRoute) } +
            apps.map { SearchEntry(it.name, notificationsPath, NotificationAppDetailRoute(it.packageName), it.packageName) }
        SearchIndex.matches(catalogue + live, q)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(q: String) { _query.value = q }
}

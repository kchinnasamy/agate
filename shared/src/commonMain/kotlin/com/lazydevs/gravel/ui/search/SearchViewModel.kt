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
import kotlinx.coroutines.flow.flow
import org.jetbrains.compose.resources.getString
import com.lazydevs.gravel.res.*
import kotlinx.coroutines.flow.stateIn

/** The fixed catalogue plus whatever the watch and the notification list currently offer. */
class SearchViewModel(
    watchSettings: WatchSettingsRepository,
    notifications: NotificationSettings,
    /** Fixed screens and settings; a parameter so tests can supply their own. */
    catalogue: suspend () -> List<SearchEntry> = { SearchCatalogue.build() },
) : ViewModel() {
    private val fixed = flow { emit(catalogue()) }
    private val paths = flow {
        emit(
            getString(Res.string.tab_watch) + " › " + getString(Res.string.watch_settings_title) to
                getString(Res.string.tab_phone) + " › " + getString(Res.string.notification_apps_title),
        )
    }
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val results: StateFlow<List<SearchEntry>> = combine(_query, watchSettings.prefs, notifications.apps, fixed, paths) { q, prefs, apps, base, (watchPath, notifPath) ->
        val live = prefs.map { SearchEntry(it.name, watchPath, WatchSettingsRoute) } +
            apps.map { SearchEntry(it.name, notifPath, NotificationAppDetailRoute(it.packageName), it.packageName) }
        SearchIndex.matches(base + live, q)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(q: String) { _query.value = q }
}

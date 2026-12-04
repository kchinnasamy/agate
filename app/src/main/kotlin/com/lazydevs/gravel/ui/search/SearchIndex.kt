package com.lazydevs.gravel.ui.search

import androidx.navigation3.runtime.NavKey

/** One thing the search can jump to: a screen, a setting on it, or an app's notification page. */
data class SearchEntry(
    val title: String,
    /** Where it lives, e.g. "Phone › Notifications › More options". */
    val path: String,
    val route: NavKey,
    /** Extra words people might type for it, lower-case. */
    val keywords: String = "",
)

object SearchIndex {
    /** Case-insensitive; titles that start with the query rank first, then title matches, then path or keyword matches. */
    fun matches(entries: List<SearchEntry>, query: String): List<SearchEntry> {
        val q = query.trim().lowercase()
        if (q.length < 2) return emptyList()
        return entries.mapNotNull { e ->
            val title = e.title.lowercase()
            val rank = when {
                title.startsWith(q) -> 0
                title.contains(q) -> 1
                e.keywords.contains(q) || e.path.lowercase().contains(q) -> 2
                else -> return@mapNotNull null
            }
            rank to e
        }.sortedWith(compareBy({ it.first }, { it.second.title })).map { it.second }
    }
}

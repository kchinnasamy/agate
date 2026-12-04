package com.lazydevs.gravel.store

import com.lazydevs.gravel.apps.LockerAppKind

/** A public app store feed: the Pebble appstore API plus its Algolia search index. */
data class StoreSource(
    val id: String,
    val name: String,
    /** e.g. https://appstore-api.rebble.io/api */
    val feedUrl: String,
    val algoliaAppId: String,
    val algoliaKey: String,
    val algoliaIndex: String,
) {
    companion object {
        val CORE = StoreSource(
            id = "core", name = "Core Devices", feedUrl = "https://appstore-api.repebble.com/api",
            algoliaAppId = "GM3S9TRYO4", algoliaKey = "0b83b4f8e4e8e9793d2f1f93c21894aa", algoliaIndex = "apps",
        )
        val REBBLE = StoreSource(
            id = "rebble", name = "Rebble", feedUrl = "https://appstore-api.rebble.io/api",
            algoliaAppId = "7683OW76EQ", algoliaKey = "252f4938082b8693a8a9fc0157d1d24f", algoliaIndex = "rebble-appstore-production",
        )
        val ALL = listOf(CORE, REBBLE)
    }
}

data class StoreApp(
    val id: String,
    val uuid: String,
    val title: String,
    val author: String,
    val kind: LockerAppKind,
    val iconUrl: String?,
    val listImageUrl: String?,
    val screenshots: List<String>,
    val hearts: Int,
    val description: String,
    val category: String,
    /** Direct .pbw download; only present on full records, not search hits. */
    val pbwUrl: String?,
    /** Version of the latest release, when the feed includes it. */
    val version: String? = null,
    /** Watch platform codenames the store says it supports. Empty means unknown. */
    val platforms: Set<String>,
)

data class StoreCollection(val name: String, val slug: String, val apps: List<StoreApp>, val moreUrl: String?)

data class StoreHome(val collections: List<StoreCollection>)

data class StorePage(val apps: List<StoreApp>, val nextUrl: String?)

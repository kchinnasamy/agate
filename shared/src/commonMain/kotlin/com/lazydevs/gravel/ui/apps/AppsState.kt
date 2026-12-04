package com.lazydevs.gravel.ui.apps

import com.lazydevs.gravel.apps.LockerAppKind
import com.lazydevs.gravel.apps.LockerAppRow
import com.lazydevs.gravel.apps.PermissionAsk

data class AppsState(
    val loading: Boolean = true,
    val apps: List<LockerAppRow> = emptyList(),
    val installing: String? = null,
    /** One-shot user message (install result, removal); the UI clears it after showing. */
    val message: String? = null,
    /** A sideload waiting for the user to answer its permission questions. */
    val review: PendingInstall? = null,
    val updates: UpdateState = UpdateState(),
) {
    val watchfaces get() = apps.filter { it.kind == LockerAppKind.Watchface }.sortedBy { it.order }
    val watchapps get() = apps.filter { it.kind == LockerAppKind.Watchapp }.sortedBy { it.order }
}

data class PendingInstall(val file: kotlinx.io.files.Path, val asks: List<PermissionAsk>)

/** Result of the last store update check; [available] maps app id to the store's newer release. */
data class UpdateState(
    val checking: Boolean = false,
    val checked: Boolean = false,
    val available: Map<String, com.lazydevs.gravel.store.StoreApp> = emptyMap(),
)

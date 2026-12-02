package com.lazydevs.gravel.ui.apps

import com.lazydevs.gravel.apps.LockerAppKind
import com.lazydevs.gravel.apps.LockerAppRow

data class AppsState(
    val loading: Boolean = true,
    val apps: List<LockerAppRow> = emptyList(),
    val installing: String? = null,
    /** One-shot user message (install result, removal); the UI clears it after showing. */
    val message: String? = null,
) {
    val watchfaces get() = apps.filter { it.kind == LockerAppKind.Watchface }
    val watchapps get() = apps.filter { it.kind == LockerAppKind.Watchapp }
}

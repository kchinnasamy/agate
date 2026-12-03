package com.lazydevs.gravel.calls

/**
 * Phone-call support on the watch (caller shown, answer/decline). libpebble3 does the work; it
 * needs these runtime permissions and, for full control, the companion-device link.
 */
interface CallAccess {
    /** Runtime permissions the UI must request. */
    val permissions: List<String>

    val isGranted: Boolean

    /** Tell libpebble3 the grants changed, so it starts syncing contacts and missed calls. */
    fun onGranted()
}

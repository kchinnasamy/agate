package com.lazydevs.agate.activity

import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/** One thing an app had a plugin do on the phone, such as changing a watch setting. */
data class ActivityEntry(
    val time: Instant,
    val appId: String,
    /** Null for an app no longer installed. */
    val appName: String?,
    val pluginId: String,
    val pluginName: String?,
    val action: ActivityAction,
    /** Null when it worked. */
    val error: String?,
)

sealed interface ActivityAction {
    data class WatchSettingOn(val setting: String, val on: Boolean) : ActivityAction
    data class WatchSettingValue(val setting: String, val value: String) : ActivityAction
    /** Any other action: the plugin's own description of it, or its name. */
    data class Other(val description: String) : ActivityAction
}

/** The apps allowed one permission, by the permission's name (`Internet`, `Timeline`). */
data class PermissionUse(val permission: String, val holders: List<PermissionHolder>)

data class PermissionHolder(
    val appId: String,
    val appName: String?,
    /** The websites, phone apps or files it covers; empty when it isn't scoped. */
    val scopes: List<String>,
    /** The permission covers every website or every phone app, not a list. */
    val unscoped: Boolean,
    /** Null if the app hasn't used it yet. */
    val lastUsed: Instant?,
    /** Allowed by default, not by the user's answer. */
    val automatic: Boolean,
)

/** What apps did with plugins, and which apps hold which permissions. Free of library types. */
interface AppActivityRepository {
    /** Newest first, over the last [keptDays] days. */
    val activity: Flow<List<ActivityEntry>>

    /** Permissions some app is allowed, each with its apps, most recently used first. */
    val permissionUse: Flow<List<PermissionUse>>

    val keptDays: Int

    /** Each app's network traffic over the last [dataUsageDays] days, heaviest first. */
    val dataUsage: Flow<List<AppDataUsage>>

    val dataUsageDays: Int
}

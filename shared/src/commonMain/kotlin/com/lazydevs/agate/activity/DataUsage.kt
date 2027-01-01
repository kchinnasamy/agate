package com.lazydevs.agate.activity

import io.rebble.libpebblecommon.permissions.domainOf
import io.rebble.libpebblecommon.plugin.Connections
import io.rebble.libpebblecommon.plugin.PluginPermissions
import kotlin.uuid.Uuid

/** Where an app's traffic went. */
sealed interface Destination {
    data class Website(val domain: String) : Destination
    /** A legacy app, which may reach any website, so its traffic isn't split by site. */
    data object AnyWebsite : Destination
    data object LocalNetwork : Destination
}

data class Traffic(val requests: Long, val sentBytes: Long, val receivedBytes: Long, val mobileBytes: Long) {
    val totalBytes: Long get() = sentBytes + receivedBytes
    operator fun plus(other: Traffic) =
        Traffic(requests + other.requests, sentBytes + other.sentBytes, receivedBytes + other.receivedBytes, mobileBytes + other.mobileBytes)
    companion object {
        val NONE = Traffic(0, 0, 0, 0)
    }
}

/** One app's network traffic over the kept days, with where it went, heaviest first. */
data class AppDataUsage(
    val appId: String,
    /** Null for an app no longer installed. */
    val appName: String?,
    val total: Traffic,
    val byDestination: List<Pair<Destination, Traffic>>,
)

/** One day's traffic for one app, permission and connection, as libpebble3 records it. */
data class UsageRow(
    val appUuid: Uuid,
    /** `Internet/<domain>`, `LocalNetwork`, or `GlobalInternet` for a legacy app. */
    val permission: String,
    /** One of libpebble3's `Connections`, such as `Cellular`. */
    val connection: String,
    val requests: Long,
    val sentBytes: Long,
    val receivedBytes: Long,
)

/** Each app's traffic, the heaviest app and destination first. */
fun dataUsage(rows: List<UsageRow>, titles: Map<Uuid, String>): List<AppDataUsage> =
    rows.groupBy { it.appUuid }
        .map { (app, appRows) ->
            val byDestination = appRows.groupBy { it.destination() }
                .map { (destination, rows) -> destination to rows.fold(Traffic.NONE) { sum, row -> sum + row.traffic() } }
                .sortedWith(compareByDescending<Pair<Destination, Traffic>> { it.second.totalBytes }.thenByDescending { it.second.requests })
            AppDataUsage(app.toString(), titles[app], byDestination.fold(Traffic.NONE) { sum, (_, t) -> sum + t }, byDestination)
        }
        .sortedWith(compareByDescending<AppDataUsage> { it.total.totalBytes }.thenByDescending { it.total.requests })

private fun UsageRow.destination(): Destination =
    domainOf(permission)?.let { Destination.Website(it) }
        ?: if (permission == PluginPermissions.LOCAL_NETWORK) Destination.LocalNetwork else Destination.AnyWebsite

private fun UsageRow.traffic() =
    Traffic(requests, sentBytes, receivedBytes, if (connection == Connections.CELLULAR) sentBytes + receivedBytes else 0)

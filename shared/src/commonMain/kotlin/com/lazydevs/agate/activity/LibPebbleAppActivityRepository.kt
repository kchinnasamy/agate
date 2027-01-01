package com.lazydevs.agate.activity

import io.rebble.libpebblecommon.DATA_USAGE_KEPT_DAYS
import io.rebble.libpebblecommon.PLUGIN_ACTION_LOG_KEPT_DAYS
import io.rebble.libpebblecommon.connection.LibPebble
import io.rebble.libpebblecommon.database.entity.PluginActionLogEntity
import io.rebble.libpebblecommon.permissions.PermissionStatus
import io.rebble.libpebblecommon.permissions.domainOf
import io.rebble.libpebblecommon.permissions.fileScopeOf
import io.rebble.libpebblecommon.permissions.packageOf
import io.rebble.libpebblecommon.permissions.permissionOf
import io.rebble.libpebblecommon.plugin.ActionDeclaration.Companion.PARAM_INSTANCE_ID
import io.rebble.libpebblecommon.plugin.BuiltInPlugins
import io.rebble.libpebblecommon.plugin.PluginMetadata
import io.rebble.libpebblecommon.plugin.WatchSettingsActions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Instant
import kotlin.uuid.Uuid

class LibPebbleAppActivityRepository(private val lib: LibPebble) : AppActivityRepository {

    private val titles: Flow<Map<Uuid, String>> =
        lib.getAllLockerBasicInfo().map { apps -> apps.associate { it.id to it.title } }

    override val keptDays: Int = PLUGIN_ACTION_LOG_KEPT_DAYS

    override val activity: Flow<List<ActivityEntry>> =
        combine(lib.pluginActionLog(), titles, lib.nativePlugins(), lib.watchPrefs) { log, titles, builtIns, prefs ->
            // Pbw plugins register as the locker loads, so they are read again with each change.
            val plugins = (lib.getAllPlugins() + builtIns).distinctBy { it.pluginUuid }
            activityEntries(log, titles, plugins, prefs.associate { it.pref.id to it.pref.displayName })
        }

    override val dataUsageDays: Int = DATA_USAGE_KEPT_DAYS

    override val dataUsage: Flow<List<AppDataUsage>> =
        combine(lib.appDataUsage(DATA_USAGE_KEPT_DAYS), titles) { rows, titles ->
            dataUsage(rows.map { UsageRow(it.appUuid, it.permission, it.connection, it.requests, it.sentBytes, it.receivedBytes) }, titles)
        }

    override val permissionUse: Flow<List<PermissionUse>> =
        combine(lib.appPermissionStatuses(null), titles) { statuses, titles ->
            permissionUse(
                statuses.orEmpty()
                    .filter { it.status == PermissionStatus.Granted || it.status == PermissionStatus.AllowedAutomatically }
                    .map { PermissionRow(it.appUuid, it.permission, it.status == PermissionStatus.AllowedAutomatically, it.lastUsedAtMs) },
                titles,
            )
        }
}

/** One permission an app is allowed, as libpebble3 reports it. */
data class PermissionRow(val appUuid: Uuid, val key: String, val automatic: Boolean, val lastUsedAtMs: Long?)

/** Allowed permissions grouped by name, each with its apps, the most recently used first. */
fun permissionUse(rows: List<PermissionRow>, titles: Map<Uuid, String>): List<PermissionUse> =
    rows.groupBy { permissionOf(it.key) }
        .map { (permission, forPermission) ->
            PermissionUse(
                permission,
                forPermission.groupBy { it.appUuid }
                    .map { (app, appRows) ->
                        PermissionHolder(
                            appId = app.toString(),
                            appName = titles[app],
                            scopes = appRows.mapNotNull { domainOf(it.key) ?: packageOf(it.key) ?: fileScopeOf(it.key) }.distinct(),
                            unscoped = appRows.any { it.key == permissionOf(it.key) },
                            lastUsed = appRows.mapNotNull { it.lastUsedAtMs }.maxOrNull()?.let(Instant::fromEpochMilliseconds),
                            automatic = appRows.all { it.automatic },
                        )
                    }
                    .sortedByDescending { it.lastUsed },
            )
        }
        .sortedBy { it.permission }

/** The action log with names filled in; [settingNames] maps a watch setting's id to its name. */
fun activityEntries(
    log: List<PluginActionLogEntity>,
    titles: Map<Uuid, String>,
    plugins: List<PluginMetadata>,
    settingNames: Map<String, String>,
): List<ActivityEntry> = log.map { row ->
    val plugin = plugins.firstOrNull { it.pluginUuid == row.pluginUuid }
    ActivityEntry(
        time = Instant.fromEpochMilliseconds(row.atMs),
        appId = row.appUuid.toString(),
        appName = titles[row.appUuid],
        pluginId = row.pluginUuid.toString(),
        pluginName = plugin?.name ?: titles[row.pluginUuid],
        action = row.watchSetting(settingNames, titles)
            ?: ActivityAction.Other(plugin?.action(row.action)?.description?.takeIf { it.isNotBlank() } ?: row.action),
        error = row.error,
    )
}

/** Watch Settings is the one plugin whose arguments are kept, so its actions can be spelled out. */
private fun PluginActionLogEntity.watchSetting(settingNames: Map<String, String>, titles: Map<Uuid, String>): ActivityAction? {
    if (pluginUuid != BuiltInPlugins.WATCH_SETTINGS) return null
    val json = try {
        Json.parseToJsonElement(args).jsonObject
    } catch (e: Exception) {
        return null
    }
    val id = json[PARAM_INSTANCE_ID]?.jsonPrimitive?.contentOrNull ?: return null
    val name = settingNames[id] ?: id
    return when (action) {
        WatchSettingsActions.SET_ON -> json["on"]?.jsonPrimitive?.booleanOrNull?.let { ActivityAction.WatchSettingOn(name, it) }
        WatchSettingsActions.SET_VALUE -> json["value"]?.jsonPrimitive?.contentOrNull?.let { value ->
            // A quick-launch setting's value is an app id; show the app's name.
            val app = runCatching { Uuid.parse(value) }.getOrNull()?.let { titles[it] }
            ActivityAction.WatchSettingValue(name, app ?: value)
        }
        else -> null
    }
}

package com.lazydevs.agate.activity

import io.rebble.libpebblecommon.database.entity.PluginActionLogEntity
import io.rebble.libpebblecommon.plugin.BuiltInPlugins
import io.rebble.libpebblecommon.plugin.PluginMetadata
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlin.uuid.Uuid

class AppActivityTest {

    private val face = Uuid.parse("5e32eb47-cdf2-4c9a-8dea-0f377794064c")
    private val other = Uuid.parse("11111111-2222-3333-4444-555555555555")
    private val plugin = Uuid.parse("99999999-0000-0000-0000-000000000001")
    private val titles = mapOf(face to "Readout", other to "Gridlock")

    private fun logRow(pluginUuid: Uuid, action: String, args: String = "", error: String? = null, app: Uuid = face) =
        PluginActionLogEntity(atMs = 1_000, appUuid = app, pluginUuid = pluginUuid, action = action, args = args, error = error)

    @Test
    fun `watch setting actions are spelled out with the setting's name`() {
        val entries = activityEntries(
            listOf(
                logRow(BuiltInPlugins.WATCH_SETTINGS, "set_on", """{"instanceId":"motion_backlight","on":false}"""),
                logRow(BuiltInPlugins.WATCH_SETTINGS, "set_value", """{"instanceId":"quick_launch_up","value":"$other"}"""),
            ),
            titles, plugins = emptyList(), settingNames = mapOf("motion_backlight" to "Motion backlight"),
        )
        assertEquals(
            listOf(
                ActivityAction.WatchSettingOn("Motion backlight", false),
                ActivityAction.WatchSettingValue("quick_launch_up", "Gridlock"),
            ),
            entries.map { it.action },
        )
        assertEquals("Readout", entries.first().appName)
    }

    @Test
    fun `other actions use the plugin's name, and a removed app has no name`() {
        val metadata = PluginMetadata(plugin, "Weather", "", emptyList(), emptyList())
        val entry = activityEntries(
            listOf(logRow(plugin, "refresh", error = "timeout", app = Uuid.random())),
            titles, listOf(metadata), emptyMap(),
        ).single()
        assertEquals(ActivityAction.Other("refresh"), entry.action)
        assertEquals("Weather", entry.pluginName)
        assertEquals(null, entry.appName)
        assertEquals("timeout", entry.error)
        assertEquals(Instant.fromEpochMilliseconds(1_000), entry.time)
    }

    @Test
    fun `broken watch setting arguments fall back to the action's name`() {
        val entry = activityEntries(listOf(logRow(BuiltInPlugins.WATCH_SETTINGS, "set_on", "not json")), titles, emptyList(), emptyMap()).single()
        assertEquals(ActivityAction.Other("set_on"), entry.action)
    }

    @Test
    fun `permissions group scoped keys, and apps are ordered by last use`() {
        val uses = permissionUse(
            listOf(
                PermissionRow(face, "Internet/api.example.com", automatic = false, lastUsedAtMs = 5_000),
                PermissionRow(face, "Internet/cdn.example.com", automatic = false, lastUsedAtMs = null),
                PermissionRow(other, "Internet", automatic = true, lastUsedAtMs = 9_000),
                PermissionRow(face, "Timeline", automatic = true, lastUsedAtMs = null),
            ),
            titles,
        )
        assertEquals(listOf("Internet", "Timeline"), uses.map { it.permission })
        val internet = uses.first().holders
        assertEquals(listOf("Gridlock", "Readout"), internet.map { it.appName })
        assertEquals(PermissionHolder(other.toString(), "Gridlock", emptyList(), unscoped = true, Instant.fromEpochMilliseconds(9_000), automatic = true), internet[0])
        assertEquals(listOf("api.example.com", "cdn.example.com"), internet[1].scopes)
        assertEquals(false, internet[1].unscoped)
        assertEquals(null, uses[1].holders.single().lastUsed)
    }
}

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

    @Test
    fun `data usage adds up days and connections per site, heaviest first, with mobile data split out`() {
        val usage = dataUsage(
            listOf(
                UsageRow(face, "Internet/api.example.com", "Wi-Fi", requests = 3, sentBytes = 100, receivedBytes = 900),
                UsageRow(face, "Internet/api.example.com", "Cellular", requests = 1, sentBytes = 50, receivedBytes = 450),
                UsageRow(face, "LocalNetwork", "Wi-Fi", requests = 1, sentBytes = 10, receivedBytes = 10),
                UsageRow(other, "GlobalInternet", "Wi-Fi", requests = 9, sentBytes = 5_000, receivedBytes = 5_000),
            ),
            titles,
        )
        assertEquals(listOf("Gridlock", "Readout"), usage.map { it.appName })
        assertEquals(listOf(Destination.AnyWebsite to Traffic(9, 5_000, 5_000, 0)), usage[0].byDestination)
        val readout = usage[1]
        assertEquals(Traffic(5, 160, 1_360, 500), readout.total)
        assertEquals(
            listOf(
                Destination.Website("api.example.com") to Traffic(4, 150, 1_350, 500),
                Destination.LocalNetwork to Traffic(1, 10, 10, 0),
            ),
            readout.byDestination,
        )
    }

    @Test
    fun `byte labels`() {
        assertEquals("999 B", com.lazydevs.agate.ui.activity.bytesLabel(999))
        assertEquals("1.5 KB", com.lazydevs.agate.ui.activity.bytesLabel(1_500))
        assertEquals("2.3 MB", com.lazydevs.agate.ui.activity.bytesLabel(2_340_000))
    }
}

package com.lazydevs.gravel.apps

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppVersionsAndBackupTest {
    @Test
    fun `numeric segments compare as numbers`() {
        assertTrue(AppVersions.isNewer("1.2.10", "1.2.9"))
        assertTrue(AppVersions.isNewer("2.0", "1.9.9"))
        assertTrue(AppVersions.isNewer("v1.3", "1.2.1"))
        assertFalse(AppVersions.isNewer("1.2.1", "1.2.1"))
        assertFalse(AppVersions.isNewer("1.2", "1.2.0"))
        assertFalse(AppVersions.isNewer(null, "1.0"))
        assertFalse(AppVersions.isNewer("1.1", null))
    }

    @Test
    fun `backup round-trips and skips system apps`() {
        val apps = listOf(
            LockerAppRow("u1", "Face", "dev", "1.0", LockerAppKind.Watchface, sideloaded = true, system = false),
            LockerAppRow("u2", "Settings", "Pebble", null, LockerAppKind.Watchapp, sideloaded = false, system = true),
        )
        val json = AppListBackup.export(apps, now = 42L)
        val entries = AppListBackup.parse(json)!!
        assertEquals(listOf(AppBackupEntry("u1", "Face", "Watchface", "1.0")), entries)
        assertNull(AppListBackup.parse("not json"))
        assertNull(AppListBackup.parse("""{"something":"else"}"""))
    }
}

package com.lazydevs.gravel.firmware

import io.rebble.libpebblecommon.connection.FirmwareUpdateCheckResult
import io.rebble.libpebblecommon.services.FirmwareVersion
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

class GitHubReleasesTest {
    private fun fw(tag: String) = FirmwareVersion.from(tag, isRecovery = false, gitHash = "", timestamp = Instant.fromEpochMilliseconds(0), isDualSlot = false, isSlot0 = false)!!

    private fun release(tag: String, assets: List<String>, prerelease: Boolean = false, body: String = "notes") = """
        {"tag_name":"$tag","name":"$tag","draft":false,"prerelease":$prerelease,"published_at":"2026-11-30T09:07:39Z","body":"$body",
         "assets":[${assets.joinToString(",") { """{"name":"$it","browser_download_url":"https://example.invalid/$tag/$it"}""" }}]}
    """.trimIndent()

    private val json = "[" + listOf(
        release("v4.28.0", listOf("normal_obelix_pvt_v4.28.0.pbz"), prerelease = true),
        release("v4.27.6", listOf("normal_obelix_pvt_v4.27.6_slot0.pbz", "normal_obelix_pvt_v4.27.6.pbz", "normal_asterix_v4.27.6.pbz")),
        release("v4.27.5", listOf("normal_obelix_pvt_v4.27.5.pbz")),
    ).joinToString(",") + "]"

    @Test
    fun `offers the newest stable full pbz for the board`() {
        val result = GitHubReleases.pick(json, "obelix_pvt", fw("v4.27.5"))
        val found = assertIs<FirmwareUpdateCheckResult.FoundUpdate>(result)
        assertEquals("v4.27.6", found.version.stringVersion)
        assertEquals("https://example.invalid/v4.27.6/normal_obelix_pvt_v4.27.6.pbz", found.url)
        assertEquals("notes", found.notes)
    }

    @Test
    fun `same version is not an update even with a different build timestamp`() {
        val current = FirmwareVersion.from("v4.27.6", false, "abc", Instant.fromEpochMilliseconds(1), false, false)!!
        assertEquals(FirmwareUpdateCheckResult.FoundNoUpdate, GitHubReleases.pick(json, "obelix_pvt", current))
    }

    @Test
    fun `newer firmware on the watch and unknown boards yield no update`() {
        assertEquals(FirmwareUpdateCheckResult.FoundNoUpdate, GitHubReleases.pick(json, "obelix_pvt", fw("v4.29.0")))
        assertEquals(FirmwareUpdateCheckResult.FoundNoUpdate, GitHubReleases.pick(json, "snowy_dvt", fw("v3.0.0")))
    }

    @Test
    fun `source caches the release list unless forced and reports network failures`() = runTest {
        var fetches = 0
        var fail = false
        var clock = 0L
        val source = GitHubFirmwareSource(fetch = { fetches++; if (fail) throw java.io.IOException("offline") else json }, now = { clock })
        val current = fw("v4.27.5")
        assertIs<FirmwareUpdateCheckResult.FoundUpdate>(source.check("obelix_pvt", current, force = false))
        assertIs<FirmwareUpdateCheckResult.FoundUpdate>(source.check("obelix_pvt", current, force = false))
        assertEquals(1, fetches)
        source.check("obelix_pvt", current, force = true)
        assertEquals(2, fetches)
        clock += 7 * 60 * 60 * 1000L
        fail = true
        val failed = source.check("obelix_pvt", current, force = false)
        assertIs<FirmwareUpdateCheckResult.UpdateCheckFailed>(failed)
        assertEquals("offline", failed.error)
    }
}

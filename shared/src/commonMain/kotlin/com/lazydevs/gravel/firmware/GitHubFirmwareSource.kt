package com.lazydevs.gravel.firmware

import com.lazydevs.gravel.core.FirmwareUpdateSource
import com.lazydevs.gravel.net.Http
import io.rebble.libpebblecommon.connection.FirmwareUpdateCheckResult
import io.rebble.libpebblecommon.services.FirmwareVersion
import io.rebble.libpebblecommon.services.WatchInfo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.io.IOException
import kotlin.time.Instant

/**
 * Reads the PebbleOS releases published by Core Devices on GitHub. Each release carries one
 * full `normal_<board>_v<version>.pbz` per board (for example `normal_obelix_pvt_v4.27.6.pbz`),
 * which is exactly what the watch's hardware revision string names. Pure, so unit-tested.
 */
object GitHubReleases {
    const val RELEASES_URL = "https://api.github.com/repos/coredevices/PebbleOS/releases?per_page=20"
    const val RELEASES_PAGE = "https://github.com/coredevices/PebbleOS/releases"

    /** Newest stable release with a full .pbz for [revision] that is newer than [current]. */
    fun pick(releasesJson: String, revision: String, current: FirmwareVersion): FirmwareUpdateCheckResult {
        val assetName = Regex("^normal_${Regex.escape(revision)}_v[0-9]+\\.[0-9]+\\.[0-9]+\\.pbz$")
        var best: FirmwareUpdateCheckResult.FoundUpdate? = null
        for (element in Json.parseToJsonElement(releasesJson).jsonArray) {
            val release = element.jsonObject
            if (release["draft"]?.jsonPrimitive?.booleanOrNull == true) continue
            if (release["prerelease"]?.jsonPrimitive?.booleanOrNull == true) continue
            val tag = release["tag_name"]?.jsonPrimitive?.contentOrNull ?: continue
            val asset = release["assets"]?.jsonArray?.map { it.jsonObject }
                ?.firstOrNull { assetName.matches(it["name"]?.jsonPrimitive?.contentOrNull ?: "") } ?: continue
            val url = asset["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: continue
            val published = release["published_at"]?.jsonPrimitive?.contentOrNull
                ?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: Instant.fromEpochMilliseconds(0)
            val version = FirmwareVersion.from(
                tag = tag, isRecovery = false, gitHash = "", timestamp = published, isDualSlot = false, isSlot0 = false,
            ) ?: continue
            if (best == null || version.isNewerThan(best.version)) {
                best = FirmwareUpdateCheckResult.FoundUpdate(
                    version = version,
                    url = url,
                    notes = release["body"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    installsDirectly = false, // libpebble3 recomputes this from the running firmware
                )
            }
        }
        val found = best ?: return FirmwareUpdateCheckResult.FoundNoUpdate
        return if (found.version.isNewerThan(current)) found else FirmwareUpdateCheckResult.FoundNoUpdate
    }

    /** Number-only comparison: libpebble3's own ordering falls back to build timestamps, which
     *  would call a GitHub build of the same version "newer" than the one on the watch. */
    private fun FirmwareVersion.isNewerThan(other: FirmwareVersion): Boolean =
        compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch }) > 0
}

/**
 * libpebble3 asks on every connection; GitHub allows 60 anonymous requests an hour, so the
 * release list is cached for a few hours unless the user asks to check again.
 */
class GitHubFirmwareSource(
    private val fetch: suspend (String) -> String = { Http.get(it, mapOf("Accept" to "application/vnd.github+json")) },
    private val now: () -> Long = { kotlin.time.Clock.System.now().toEpochMilliseconds() },
) : FirmwareUpdateSource {
    private var cached: Pair<Long, String>? = null

    override suspend fun check(watch: WatchInfo, force: Boolean): FirmwareUpdateCheckResult =
        check(watch.platform.revision, watch.runningFwVersion, force)

    suspend fun check(revision: String, current: FirmwareVersion, force: Boolean): FirmwareUpdateCheckResult {
        val json = try {
            releases(force)
        } catch (e: IOException) {
            return FirmwareUpdateCheckResult.UpdateCheckFailed(e.message ?: "network error")
        }
        return runCatching { GitHubReleases.pick(json, revision, current) }
            .getOrElse { FirmwareUpdateCheckResult.UpdateCheckFailed("unexpected release list") }
    }

    private suspend fun releases(force: Boolean): String {
        val hit = cached
        if (!force && hit != null && now() - hit.first < CACHE_MS) return hit.second
        val json = fetch(GitHubReleases.RELEASES_URL)
        cached = now() to json
        return json
    }

    private companion object {
        const val CACHE_MS = 6 * 60 * 60 * 1000L
    }
}

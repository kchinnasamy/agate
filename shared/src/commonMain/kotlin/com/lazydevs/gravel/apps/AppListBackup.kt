package com.lazydevs.gravel.apps

import kotlin.time.Clock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A portable list of what is on the watch; restoring re-installs from the store by UUID. */
@Serializable
data class AppBackup(val format: Int = 1, val exported: Long, val apps: List<AppBackupEntry>)

@Serializable
data class AppBackupEntry(val uuid: String, val title: String, val kind: String, val version: String? = null)

object AppListBackup {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    fun export(apps: List<LockerAppRow>, now: Long = Clock.System.now().toEpochMilliseconds()): String = json.encodeToString(
        AppBackup(
            exported = now,
            apps = apps.filter { !it.system }.map { AppBackupEntry(it.id, it.title, it.kind.name, it.version) },
        ),
    )

    /** Null when the text is not a Gravel app list. */
    fun parse(text: String): List<AppBackupEntry>? = runCatching { json.decodeFromString<AppBackup>(text).apps }.getOrNull()
}

package com.lazydevs.agate.whatsnew

import com.lazydevs.agate.util.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * One release's notes, as written for F-Droid: `- ` lines, one change each, or (in older notes) a
 * paragraph. A closing "Android and iOS." style line says which platforms it covers.
 */
data class ReleaseNote(val versionCode: Int, val versionName: String, val text: String) {
    /** The changes, one per point: each `- ` line, or each sentence of a paragraph. */
    val points: List<String> get() = parsed.first

    /** "Android and iOS", "Android only" and the like; null when the note doesn't say. */
    val platforms: String? get() = parsed.second

    private val parsed: Pair<List<String>, String?> by lazy {
        val items = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.flatMap { line ->
            val bullet = BULLET.find(line)
            if (bullet != null) listOf(line.substring(bullet.range.last + 1).trim()) else line.split(SENTENCE_END)
        }.map { it.trim() }.filter { it.isNotEmpty() }
        val platforms = items.lastOrNull()?.takeIf { PLATFORMS.matches(it) }
        (if (platforms != null) items.dropLast(1) else items) to platforms?.removeSuffix(".")
    }

    private companion object {
        val BULLET = Regex("""^[-•*]\s+""")
        /** A sentence ends at . ! or ? followed by a space and a capital, so "v4.10" stays whole. */
        val SENTENCE_END = Regex("""(?<=[.!?])\s+(?=[A-Z"“(])""")
        val PLATFORMS = Regex("""^(Android and iOS|Android only|iOS only|Android|iOS)\.?$""")
    }
}

/**
 * Shows the release notes once after an update: every version since the one Agate last ran,
 * newest first. A fresh install shows nothing.
 */
class WhatsNew(
    private val store: KeyValueStore,
    private val currentVersion: String,
    private val notes: List<ReleaseNote> = RELEASE_NOTES,
) {
    private val current = notes.firstOrNull { it.versionName == currentVersion }
    private val _unseen = MutableStateFlow<List<ReleaseNote>>(emptyList())
    private var checked = false

    /** Notes to show now; empty once dismissed. */
    val unseen: StateFlow<List<ReleaseNote>> = _unseen

    /** Every release up to this one, for the "What's new" row. */
    val all: List<ReleaseNote> get() = notes.filter { current == null || it.versionCode <= current.versionCode }

    /**
     * Works out what to show; call once at launch. [usedBefore] tells an update from a fresh
     * install when no version was recorded yet (updates from before this feature).
     */
    fun check(usedBefore: Boolean) {
        if (checked) return
        checked = true
        val current = current ?: return dismiss() // A build with no notes of its own, such as a debug build.
        val seen = store.getString(KEY_SEEN, null)
        val seenCode = seen?.let { name -> notes.firstOrNull { it.versionName == name }?.versionCode }
        _unseen.value = when {
            seen == null -> if (usedBefore) listOf(current) else emptyList()
            seenCode == null -> emptyList()
            else -> notes.filter { it.versionCode in (seenCode + 1)..current.versionCode }
        }
        if (_unseen.value.isEmpty()) dismiss()
    }

    fun dismiss() {
        store.putString(KEY_SEEN, currentVersion)
        _unseen.value = emptyList()
    }

    companion object {
        const val PREFS_NAME = "whats_new"
        private const val KEY_SEEN = "seen_version"
    }
}

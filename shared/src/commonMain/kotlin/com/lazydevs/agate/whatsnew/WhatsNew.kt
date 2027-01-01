package com.lazydevs.agate.whatsnew

import com.lazydevs.agate.util.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** One release's notes, as written for F-Droid. */
data class ReleaseNote(val versionCode: Int, val versionName: String, val text: String)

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

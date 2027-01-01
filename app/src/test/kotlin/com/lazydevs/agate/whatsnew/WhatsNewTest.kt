package com.lazydevs.agate.whatsnew

import com.lazydevs.agate.util.KeyValueStore
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals

class WhatsNewTest {

    private class MemoryStore : KeyValueStore {
        val values = mutableMapOf<String, Any?>()
        override fun getBoolean(key: String, default: Boolean) = values[key] as? Boolean ?: default
        override fun getInt(key: String, default: Int) = values[key] as? Int ?: default
        override fun getLong(key: String, default: Long) = values[key] as? Long ?: default
        override fun getString(key: String, default: String?) = values[key] as? String ?: default
        override fun putBoolean(key: String, value: Boolean) { values[key] = value }
        override fun putInt(key: String, value: Int) { values[key] = value }
        override fun putLong(key: String, value: Long) { values[key] = value }
        override fun putString(key: String, value: String?) { values[key] = value }
    }

    private val notes = listOf(ReleaseNote(3, "1.2", "Three"), ReleaseNote(2, "1.1", "Two"), ReleaseNote(1, "1.0", "One"))
    private val store = MemoryStore()

    private fun whatsNew(version: String) = WhatsNew(store, version, notes)

    @Test
    fun `after an update, every version since the last one shows once, newest first`() {
        whatsNew("1.0").check(usedBefore = false)
        val updated = whatsNew("1.2")
        updated.check(usedBefore = true)
        assertEquals(listOf("1.2", "1.1"), updated.unseen.value.map { it.versionName })
        updated.dismiss()
        val again = whatsNew("1.2")
        again.check(usedBefore = true)
        assertEquals(emptyList(), again.unseen.value)
    }

    @Test
    fun `a fresh install shows nothing`() {
        val fresh = whatsNew("1.2")
        fresh.check(usedBefore = false)
        assertEquals(emptyList(), fresh.unseen.value)
    }

    @Test
    fun `an update from before versions were recorded shows this version's notes`() {
        val updated = whatsNew("1.2")
        updated.check(usedBefore = true)
        assertEquals(listOf("1.2"), updated.unseen.value.map { it.versionName })
    }

    @Test
    fun `a build with no notes of its own shows nothing`() {
        val debug = whatsNew("1.3-dev")
        debug.check(usedBefore = true)
        assertEquals(emptyList(), debug.unseen.value)
        assertEquals(listOf("1.2", "1.1", "1.0"), debug.all.map { it.versionName })
    }

    @Test
    fun `the generated notes match the F-Droid changelogs and this version`() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "fastlane").isDirectory }
        val changelogs = File(root, "fastlane/metadata/android/en-US/changelogs").listFiles()!!
            .associate { it.nameWithoutExtension.toInt() to it.readText().trim() }
        assertEquals(changelogs, RELEASE_NOTES.associate { it.versionCode to it.text }, "run tools/release_notes.py")
        val gradle = File(root, "app/build.gradle.kts").readText()
        val versionName = Regex("""versionName = "([^"]+)"""").find(gradle)!!.groupValues[1]
        assertEquals(versionName, RELEASE_NOTES.first().versionName, "run tools/release_notes.py after bumping the version")
    }

    @Test
    fun `dash lines are one point each, and the platform line becomes a label`() {
        val note = ReleaseNote(1, "1.0", "- New Battery screen.\n- Fixes a crash when it is 4.10 or later. Really.\n\nAndroid and iOS.")
        assertEquals(listOf("New Battery screen.", "Fixes a crash when it is 4.10 or later. Really."), note.points)
        assertEquals("Android and iOS", note.platforms)
    }

    @Test
    fun `a paragraph note is split at sentences, keeping version numbers whole`() {
        val note = ReleaseNote(1, "1.0", "Records need PebbleOS 4.10 or later. Nothing is uploaded. Android only.")
        assertEquals(listOf("Records need PebbleOS 4.10 or later.", "Nothing is uploaded."), note.points)
        assertEquals("Android only", note.platforms)
    }

    @Test
    fun `a note without a platform line has no label`() {
        assertEquals(null, ReleaseNote(1, "1.0", "One change.").platforms)
    }
}

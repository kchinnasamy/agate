package com.lazydevs.gravel.apps

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class PebbleFileKind(val extension: String) { Pbw(".pbw"), Pbz(".pbz"), Pbl(".pbl") }

/** Copies a .pbw/.pbz shared with us (content URI) into our cache so libpebble3 can read it by path. */
class PbwFiles(private val context: Context) {

    fun kindOf(uri: Uri): PebbleFileKind? {
        val name = displayName(uri) ?: return null
        return PebbleFileKind.entries.firstOrNull { name.endsWith(it.extension, ignoreCase = true) }
    }

    fun isPbw(uri: Uri): Boolean = kindOf(uri) == PebbleFileKind.Pbw

    suspend fun copyToCache(uri: Uri): File? = withContext(Dispatchers.IO) {
        val name = displayName(uri)?.takeIf { n -> PebbleFileKind.entries.any { n.endsWith(it.extension, ignoreCase = true) } }
            ?: return@withContext null
        val target = File(context.cacheDir, "pbw").apply { mkdirs() }.resolve(name.substringAfterLast('/'))
        val input = runCatching { context.contentResolver.openInputStream(uri) }.getOrNull() ?: return@withContext null
        input.use { src -> target.outputStream().use { src.copyTo(it) } }
        target
    }

    private fun displayName(uri: Uri): String? {
        if (uri.scheme == "file") return uri.lastPathSegment
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) return c.getString(0)
            }
        }
        return uri.lastPathSegment
    }
}

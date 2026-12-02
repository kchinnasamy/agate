package com.lazydevs.gravel.ui.notificationapps

import android.content.Context
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Launcher icons rendered once at list size and kept in memory, so scrolling a long list never
 * decodes the same icon twice. 256 icons at 96 px is about 9 MB at most.
 */
object AppIconCache {
    private val cache = LruCache<String, ImageBitmap>(256)

    fun peek(packageName: String, sizePx: Int): ImageBitmap? = cache.get("$packageName@$sizePx")

    suspend fun load(context: Context, packageName: String, sizePx: Int): ImageBitmap? {
        val key = "$packageName@$sizePx"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getApplicationIcon(packageName).toBitmap(sizePx, sizePx).asImageBitmap()
            }.getOrNull()?.also { cache.put(key, it) }
        }
    }
}

/** The launcher icon of [packageName]; a neutral tile until it is loaded or when unavailable. */
@Composable
fun AppIcon(packageName: String, modifier: Modifier = Modifier, size: Dp = 36.dp) {
    val shape = RoundedCornerShape(8.dp)
    val placeholder = modifier.size(size).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant)
    if (LocalInspectionMode.current) {
        Box(placeholder)
        return
    }
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    var icon by remember(packageName, sizePx) { mutableStateOf(AppIconCache.peek(packageName, sizePx)) }
    if (icon == null) {
        LaunchedEffect(packageName, sizePx) { icon = AppIconCache.load(context, packageName, sizePx) }
    }
    val bitmap = icon
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = modifier.size(size).clip(shape))
    } else {
        Box(placeholder)
    }
}

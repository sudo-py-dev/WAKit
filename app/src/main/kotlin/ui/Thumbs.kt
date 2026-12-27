package com.wakit.app.ui

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Small pictures of photos and videos. The last ones are kept, so scrolling back is quick. */
class Thumbs(
    private val files: ContentResolver,
    private val frame: suspend (link: String, atMs: Long, px: Int) -> Bitmap?,
    io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val few = io.limitedParallelism(4)
    private val kept =
        object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
            override fun sizeOf(
                key: String,
                value: Bitmap,
            ) = value.allocationByteCount
        }

    suspend fun load(
        link: String,
        isVideo: Boolean,
        px: Int,
    ): ImageBitmap? {
        val key = "$px $link"
        val picture = kept[key] ?: if (isVideo) frame(link, 0, px) else photo(link, px)
        if (picture != null) kept.put(key, picture)
        return picture?.asImageBitmap()
    }

    /** Null when it is broken or gone. The screen shows an icon. */
    private suspend fun photo(
        link: String,
        px: Int,
    ): Bitmap? =
        withContext(few) {
            try {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(files, link.toUri())) { decoder, info, _ ->
                    val size = fitInto(info.size, px)
                    decoder.setTargetSize(size.width, size.height)
                }
            } catch (_: IOException) {
                null
            } catch (_: RuntimeException) {
                null // no access any more
            }
        }
}

/** The short side becomes [px]. A smaller picture keeps its size, and a very long one does not fill the memory. */
internal fun fitInto(
    size: Size,
    px: Int,
): Size {
    val short = minOf(size.width, size.height)
    val long = maxOf(size.width, size.height)
    val scale = minOf(1.0, px / short.toDouble(), 3.0 * px / long)
    return Size((size.width * scale).toInt().coerceAtLeast(1), (size.height * scale).toInt().coerceAtLeast(1))
}

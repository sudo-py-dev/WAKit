package com.wakit.app.ui

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.util.Size
import java.io.IOException
import kotlin.math.roundToInt

/**
 * Reads a photo in the size that is needed, turned the right way.
 * [toDraw]: its dots will be read and drawn on, which the phone's fast memory for pictures does not allow.
 */
@Throws(IOException::class)
fun readPhoto(
    source: ImageDecoder.Source,
    toDraw: Boolean = false,
    sizeFor: (Size) -> Size,
): Bitmap =
    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        val size = sizeFor(info.size)
        decoder.setTargetSize(size.width, size.height)
        if (toDraw) decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }

/** Not bigger than [most], and never bigger than it is. */
internal fun Size.within(most: Size): Size {
    val scale = minOf(1f, most.width / width.toFloat(), most.height / height.toFloat())
    return Size((width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1))
}

package com.wakit.app.fit

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.Size
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import kotlin.math.roundToInt

/** A status fills the phone: 9 wide, 16 high. */
val PAGE = Size(1080, 1920)

/** The blur is made on a page this small, so it takes only a moment on every phone. */
private val SMALL = Size(54, 96)
private const val BLUR_STEPS = 3
private const val BLUR_REACH = 4

/** What fills the page around the photo. */
enum class Back { BLUR, OWN_COLOR, WHITE, BLACK }

/** The whole photo in the middle of a page, nothing cut. */
fun drawPage(
    photo: Bitmap,
    back: Back,
): Bitmap {
    val page = createBitmap(PAGE.width, PAGE.height)
    val canvas = Canvas(page)
    val smooth = Paint(Paint.FILTER_BITMAP_FLAG)
    when (back) {
        // Two steps, or the small dots would be seen
        Back.BLUR -> {
            val middle = blurred(photo).scale(PAGE.width / 4, PAGE.height / 4)
            canvas.drawBitmap(middle, null, RectF(0f, 0f, PAGE.width.toFloat(), PAGE.height.toFloat()), smooth)
        }
        Back.OWN_COLOR -> canvas.drawColor(averageOf(covering(photo).pixels()))
        Back.WHITE -> canvas.drawColor(Color.WHITE)
        Back.BLACK -> canvas.drawColor(Color.BLACK)
    }
    canvas.drawBitmap(photo, null, placeOf(photo.width, photo.height), smooth)
    return page
}

/** As big as the page allows, in the middle. */
internal fun placeOf(
    width: Int,
    height: Int,
): RectF {
    val scale = minOf(PAGE.width / width.toFloat(), PAGE.height / height.toFloat())
    val left = (PAGE.width - width * scale) / 2
    val top = (PAGE.height - height * scale) / 2
    return RectF(left, top, PAGE.width - left, PAGE.height - top)
}

/** The size to read a photo in: not bigger than the page, and never bigger than it is. */
internal fun sizeOnPage(size: Size): Size {
    val scale = minOf(1f, PAGE.width / size.width.toFloat(), PAGE.height / size.height.toFloat())
    return Size(
        (size.width * scale).roundToInt().coerceAtLeast(1),
        (size.height * scale).roundToInt().coerceAtLeast(1),
    )
}

/** The middle of the photo, filling a very small page. */
private fun covering(photo: Bitmap): Bitmap {
    val small = createBitmap(SMALL.width, SMALL.height)
    val scale = maxOf(SMALL.width / photo.width.toFloat(), SMALL.height / photo.height.toFloat())
    val wide = photo.width * scale
    val high = photo.height * scale
    val left = (SMALL.width - wide) / 2
    val top = (SMALL.height - high) / 2
    // Half the size each time keeps all of the photo's dots in the color
    val softer =
        generateSequence(photo) { if (it.width > 2 * wide && it.height > 2 * high) it.half() else null }.last()
    Canvas(small).drawBitmap(softer, null, RectF(left, top, left + wide, top + high), Paint(Paint.FILTER_BITMAP_FLAG))
    return small
}

private fun Bitmap.half() = scale((width / 2).coerceAtLeast(1), (height / 2).coerceAtLeast(1))

private fun Bitmap.pixels() = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }

private fun blurred(photo: Bitmap): Bitmap {
    val wide = SMALL.width
    val high = SMALL.height
    val soft =
        (1..BLUR_STEPS).fold(covering(photo).pixels()) { now, _ ->
            val rows = IntArray(now.size) { averageOf(now, around(it % wide, wide).map { x -> it - it % wide + x }) }
            IntArray(now.size) { averageOf(rows, around(it / wide, high).map { y -> y * wide + it % wide }) }
        }
    return Bitmap.createBitmap(soft, wide, high, Bitmap.Config.ARGB_8888)
}

private fun around(
    place: Int,
    end: Int,
) = (place - BLUR_REACH..place + BLUR_REACH).map { it.coerceIn(0, end - 1) }

private fun averageOf(
    pixels: IntArray,
    places: Iterable<Int> = pixels.indices,
): Int {
    val count = places.count()
    return Color.rgb(
        places.sumOf { Color.red(pixels[it]) } / count,
        places.sumOf { Color.green(pixels[it]) } / count,
        places.sumOf { Color.blue(pixels[it]) } / count,
    )
}

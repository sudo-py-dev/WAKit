package com.wakit.app.sticker

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.core.graphics.createBitmap
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable
import com.wakit.app.ui.within
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.math.roundToInt

/** WhatsApp's limit for a sticker that moves. */
const val MOST_ANIMATED_BYTES = 500 * 1024
private const val MOST_MS = 10_000
private const val FRAME_MS = 67 // about 15 pictures a second, as Telegram makes them

/** Less sharp first, then fewer pictures, until WhatsApp takes the size. */
internal fun shrinkToWhatsApp(pictures: List<Bitmap>): ByteArray {
    if (pictures.isEmpty()) throw IOException("No pictures")
    val tries =
        listOf(80 to 1, 60 to 1, 40 to 1, 60 to 2, 40 to 2, 25 to 2, 40 to 3, 25 to 3)
    return tries
        .asSequence()
        .map { (quality, every) ->
            val step = FRAME_MS * every
            // WhatsApp adds the frames up and refuses more than ten seconds
            val kept = pictures.filterIndexed { at, _ -> at % every == 0 }.take(MOST_MS / step)
            animatedWebp(kept.map { WebpFrame(it.onStickerPage().packed(quality), step) }, STICKER_PX)
        }.firstOrNull { it.size <= MOST_ANIMATED_BYTES } ?: throw NotTaken(Why.TOO_BIG)
}

/** Each picture of the drawing, on a square see-through page. */
internal fun drawingPictures(json: String): List<Bitmap> {
    val composition =
        LottieCompositionFactory.fromJsonStringSync(json, null).value
            ?: throw IOException("Not a Lottie drawing")
    val drawable =
        LottieDrawable().apply {
            setComposition(composition)
            setBounds(0, 0, STICKER_PX, STICKER_PX)
        }
    val length = composition.duration.toInt().coerceIn(1, MOST_MS)
    return (0 until length step FRAME_MS).map { at ->
        drawable.progress = at.toFloat() / length
        val page = createBitmap(STICKER_PX, STICKER_PX)
        drawable.draw(Canvas(page))
        page
    }
}

/** The pictures of a GIF, each drawn on see-through. */
@Suppress("DEPRECATION") // Movie is old, but it is the one way to get every picture of a GIF
internal fun gifPictures(
    files: ContentResolver,
    uri: Uri,
): List<Bitmap> {
    val movie = files.openInputStream(uri)?.use { Movie.decodeStream(it) } ?: throw IOException("Cannot open")
    val whole = Size(movie.width().coerceAtLeast(1), movie.height().coerceAtLeast(1))
    val size = whole.within(Size(STICKER_PX, STICKER_PX)) // each picture of a big one would fill the memory
    val length = movie.duration().takeIf { it > 0 }?.coerceAtMost(MOST_MS) ?: MOST_MS
    return (0 until length step FRAME_MS).map { at ->
        movie.setTime(at)
        createBitmap(size.width, size.height).also {
            val canvas = Canvas(it)
            canvas.scale(size.width / whole.width.toFloat(), size.height / whole.height.toFloat())
            movie.draw(canvas, 0f, 0f)
        }
    }
}

/** The pictures of a WebM. Android gives them without see-through, so the back stays as it is. */
internal fun webmPictures(
    files: ContentResolver,
    uri: Uri,
): List<Bitmap> {
    val reader = MediaMetadataRetriever()
    try {
        files.openFileDescriptor(uri, "r")?.use { reader.setDataSource(it.fileDescriptor) }
            ?: throw IOException("Cannot open")
        val length =
            reader
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtMost(MOST_MS.toLong())
                ?: throw IOException("No length")
        return (0L until length step FRAME_MS.toLong()).mapNotNull { at ->
            reader.getScaledFrameAtTime(
                at * 1_000,
                MediaMetadataRetriever.OPTION_CLOSEST,
                STICKER_PX,
                STICKER_PX,
            )
        }
    } finally {
        reader.release()
    }
}

/** The whole picture on a square see-through page. Nothing is cut and nothing is stretched. */
internal fun Bitmap.onStickerPage(): Bitmap {
    val page = createBitmap(STICKER_PX, STICKER_PX)
    val scale = minOf(STICKER_PX / width.toFloat(), STICKER_PX / height.toFloat())
    val wide = (width * scale).roundToInt().coerceAtLeast(1)
    val tall = (height * scale).roundToInt().coerceAtLeast(1)
    val left = (STICKER_PX - wide) / 2f
    val top = (STICKER_PX - tall) / 2f
    Canvas(page).drawBitmap(this, null, RectF(left, top, left + wide, top + tall), Paint(Paint.FILTER_BITMAP_FLAG))
    return page
}

@Suppress("DEPRECATION") // the new name is only there from Android 11
private val webp = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP

internal fun Bitmap.packed(quality: Int): ByteArray {
    val out = ByteArrayOutputStream()
    if (!compress(webp, quality, out)) throw IOException("Cannot write")
    return out.toByteArray()
}

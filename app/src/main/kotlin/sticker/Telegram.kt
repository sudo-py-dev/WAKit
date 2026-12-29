package com.wakit.app.sticker

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.graphics.createBitmap
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable
import com.wakit.app.ui.readPhoto
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPInputStream
import kotlin.math.roundToInt

/** WhatsApp's limit for a sticker that moves. */
const val MOST_ANIMATED_BYTES = 500 * 1024
private const val MOST_MS = 10_000
private const val FRAME_MS = 67 // about 15 pictures a second, as Telegram makes them

enum class TelegramKind { STILL, MOVING, LOTTIE, ARCHIVE, OTHER }

/** What a file is, from its name and what Android calls it. A .tgs is a drawing, not a picture. */
fun telegramKind(
    name: String,
    mime: String?,
): TelegramKind =
    when {
        name.endsWith(".tgs", true) || mime == "application/x-tgsticker" -> TelegramKind.LOTTIE
        name.endsWith(".webm", true) || name.endsWith(".gif", true) -> TelegramKind.MOVING
        mime == "video/webm" || mime == "image/gif" -> TelegramKind.MOVING
        name.substringAfterLast('.', "").lowercase() in setOf("webp", "png", "jpg", "jpeg") -> TelegramKind.STILL
        mime?.startsWith("image/") == true -> TelegramKind.STILL
        else -> TelegramKind.OTHER
    }

/** A Telegram sticker, ready for WhatsApp: 512 by 512, see-through where it was, small enough. */
class Converted(
    val name: String,
    val bytes: ByteArray,
    val isMoving: Boolean,
)

/** The first two bytes of the file, without reading the rest of it. */
private fun InputStream.firstBytes(): ByteArray {
    val head = ByteArray(2)
    var got = 0
    while (got < head.size) {
        val read = read(head, got, head.size - got)
        if (read < 0) break
        got += read
    }
    return head.copyOf(got)
}

/** What the first bytes say, whatever the file is called and whatever Android calls it. */
internal fun sniffKind(head: ByteArray): TelegramKind? =
    when {
        head.size >= 2 && head[0] == 0x1F.toByte() && head[1] == 0x8B.toByte() -> TelegramKind.LOTTIE
        head.size >= 2 && head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte() -> TelegramKind.ARCHIVE
        else -> null
    }

fun convertTelegram(
    files: ContentResolver,
    uri: Uri,
    name: String,
): Converted {
    val outName = name.substringBeforeLast('.').ifBlank { "sticker" } + ".webp"
    val sniffed = files.openInputStream(uri)?.use { it.firstBytes() }?.let(::sniffKind)
    return when (sniffed ?: telegramKind(name, files.getType(uri))) {
        TelegramKind.ARCHIVE -> throw IOException("A zip, not a sticker")
        TelegramKind.OTHER -> throw IOException("Not a sticker")
        TelegramKind.STILL -> Converted(outName, still(files, uri), isMoving = false)
        TelegramKind.MOVING -> moving(files, uri, name, outName)
        TelegramKind.LOTTIE -> drawing(files, uri, outName)
    }
}

private fun still(
    files: ContentResolver,
    uri: Uri,
): ByteArray = stillPage(readPhoto(ImageDecoder.createSource(files, uri), toDraw = true) { it })

/** As sharp as WhatsApp's 100 KB allows. */
private fun stillPage(photo: Bitmap): ByteArray {
    val picture = photo.onStickerPage()
    return (90 downTo 10 step 10)
        .asSequence()
        .map { picture.packed(it) }
        .firstOrNull { it.size <= MOST_STICKER_BYTES } ?: throw IOException("Too big for WhatsApp")
}

/** One picture is not a moving sticker, and WhatsApp refuses a still file in a moving pack. */
private fun ready(
    outName: String,
    pictures: List<Bitmap>,
): Converted {
    if (pictures.size <= 1) {
        return Converted(outName, stillPage(pictures.firstOrNull() ?: throw IOException("No pictures")), false)
    }
    return Converted(outName, shrinkToWhatsApp(pictures), true)
}

private fun moving(
    files: ContentResolver,
    uri: Uri,
    name: String,
    outName: String,
): Converted {
    val pictures = if (name.endsWith(".gif", true)) gifPictures(files, uri) else webmPictures(files, uri)
    return ready(outName, pictures)
}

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
        }.firstOrNull { it.size <= MOST_ANIMATED_BYTES } ?: throw IOException("Too big for WhatsApp")
}

/** A .tgs is a Lottie drawing inside a gzip. Telegram draws it, and now so does the phone. */
private fun drawing(
    files: ContentResolver,
    uri: Uri,
    outName: String,
): Converted {
    val json = files.openInputStream(uri)?.use(::tgsJson) ?: throw IOException("Cannot open")
    return ready(outName, drawingPictures(json))
}

/** What the phone calls the file, or the last part of its address. */
internal fun ContentResolver.telegramName(uri: Uri): String =
    query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { row -> if (row.moveToFirst()) row.getString(0) else null }
        ?: uri.lastPathSegment.orEmpty()

/** The drawing without its gzip, as Lottie reads it. */
internal fun tgsJson(packed: InputStream): String = GZIPInputStream(packed).use { it.readBytes().decodeToString() }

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
private fun gifPictures(
    files: ContentResolver,
    uri: Uri,
): List<Bitmap> {
    val movie = files.openInputStream(uri)?.use { Movie.decodeStream(it) } ?: throw IOException("Cannot open")
    val length = movie.duration().takeIf { it > 0 }?.coerceAtMost(MOST_MS) ?: MOST_MS
    return (0 until length step FRAME_MS).map { at ->
        movie.setTime(at)
        createBitmap(movie.width().coerceAtLeast(1), movie.height().coerceAtLeast(1)).also {
            movie.draw(Canvas(it), 0f, 0f)
        }
    }
}

/** The pictures of a WebM. Android gives them without see-through, so the back stays as it is. */
private fun webmPictures(
    files: ContentResolver,
    uri: Uri,
): List<Bitmap> {
    val reader = MediaMetadataRetriever()
    try {
        reader.setDataSource(files.openFileDescriptor(uri, "r")?.fileDescriptor ?: throw IOException("Cannot open"))
        val length =
            reader
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtMost(MOST_MS.toLong())
                ?: throw IOException("No length")
        return (0L until length step FRAME_MS.toLong()).mapNotNull { at ->
            reader.getFrameAtTime(at * 1_000, MediaMetadataRetriever.OPTION_CLOSEST)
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

private fun Bitmap.packed(quality: Int): ByteArray {
    val out = ByteArrayOutputStream()
    if (!compress(webp, quality, out)) throw IOException("Cannot write")
    return out.toByteArray()
}

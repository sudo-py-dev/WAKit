package com.wakit.app.sticker

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Size
import com.wakit.app.ui.readPhoto
import com.wakit.app.ui.within
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPInputStream

/** Why a file cannot be a sticker, in words that a person can use. */
enum class Why { ARCHIVE, NOT_A_STICKER, TOO_BIG, BROKEN }

class NotTaken(
    val why: Why,
) : IOException(why.name)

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
        TelegramKind.ARCHIVE -> throw NotTaken(Why.ARCHIVE)
        TelegramKind.OTHER -> throw NotTaken(Why.NOT_A_STICKER)
        TelegramKind.STILL -> Converted(outName, still(files, uri), isMoving = false)
        TelegramKind.MOVING -> moving(files, uri, name, outName)
        TelegramKind.LOTTIE -> drawing(files, uri, outName)
    }
}

private fun still(
    files: ContentResolver,
    uri: Uri,
): ByteArray =
    stillPage(
        readPhoto(ImageDecoder.createSource(files, uri), toDraw = true) {
            it.within(Size(STICKER_PX, STICKER_PX))
        },
    )

/** As sharp as WhatsApp's 100 KB allows. */
private fun stillPage(photo: Bitmap): ByteArray {
    val picture = photo.onStickerPage()
    return (90 downTo 10 step 10)
        .asSequence()
        .map { picture.packed(it) }
        .firstOrNull { it.size <= MOST_STICKER_BYTES } ?: throw NotTaken(Why.TOO_BIG)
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

/** Telegram's own are much smaller. */
private const val MOST_DRAWING_BYTES = 5_000_000

/** The drawing without its gzip, as Lottie reads it. A small gzip can hide a huge file, so it stops in time. */
internal fun tgsJson(packed: InputStream): String {
    val json = ByteArrayOutputStream()
    val some = ByteArray(DEFAULT_BUFFER_SIZE)
    GZIPInputStream(packed).use { zip ->
        generateSequence { zip.read(some).takeIf { it >= 0 } }.forEach {
            if (json.size() + it > MOST_DRAWING_BYTES) throw NotTaken(Why.TOO_BIG)
            json.write(some, 0, it)
        }
    }
    return json.toString(Charsets.UTF_8.name())
}

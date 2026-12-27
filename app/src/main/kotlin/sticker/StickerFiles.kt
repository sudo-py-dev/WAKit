package com.wakit.app.sticker

import android.graphics.Bitmap
import android.os.Build
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream
import java.io.IOException

/** WhatsApp's own limits. */
const val MOST_STICKER_BYTES = 100 * 1024
const val MOST_TRAY_BYTES = 50 * 1024
private const val TRAY_PX = 96

@Suppress("DEPRECATION") // the new name is only there from Android 11
private val webp = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP

/** A photo that can be cropped again later. It keeps what is see-through. */
internal fun Bitmap.toSource() = pack(webp, 95)

/** As sharp as WhatsApp's limit allows. */
internal fun stickerFile(
    photo: Bitmap,
    look: Look,
): ByteArray {
    val picture = createBitmap(STICKER_PX, STICKER_PX)
    android.graphics.Canvas(picture).drawSticker(photo, look)
    return (90 downTo 10 step 10)
        .asSequence()
        .map { picture.pack(webp, it) }
        .firstOrNull { it.size < MOST_STICKER_BYTES } ?: throw IOException("Too big for WhatsApp")
}

/** The small icon of the pack. 96 x 96 without packing is 36 KB, so it always fits. */
internal fun trayFile(
    photo: Bitmap,
    look: Look,
): ByteArray {
    val picture = createBitmap(STICKER_PX, STICKER_PX)
    android.graphics.Canvas(picture).drawSticker(photo, look)
    return picture.scale(TRAY_PX, TRAY_PX).pack(Bitmap.CompressFormat.PNG, 100)
}

private fun Bitmap.pack(
    format: Bitmap.CompressFormat,
    quality: Int,
): ByteArray {
    val out = ByteArrayOutputStream()
    if (!compress(format, quality, out)) throw IOException("Cannot write")
    return out.toByteArray()
}

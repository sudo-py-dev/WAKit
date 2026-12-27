package com.wakit.app.fit

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import com.wakit.app.ui.readPhoto
import com.wakit.app.ui.within
import java.io.File
import java.io.IOException

private const val JPEG_QUALITY = 95

/** The one photo that is being fitted. It is a copy, so it is still here after Android closed the app. */
class FitStore(
    private val folder: File,
    private val files: ContentResolver,
) {
    private val photo = File(folder, "photo")

    /** Only this folder can be read by WhatsApp. */
    private val ready = File(folder, "ready")

    val hasPhoto get() = photo.isFile

    /** The photo before it stays until all of the new one is here. */
    fun keep(uri: Uri): Bitmap {
        folder.mkdirs()
        val part = File(folder, "photo.part")
        val from = files.openInputStream(uri) ?: throw IOException("Cannot open")
        from.use { input -> part.outputStream().use { input.copyTo(it) } }
        val picture = read(part)
        if (!part.renameTo(photo)) throw IOException("Cannot keep")
        ready.deleteRecursively()
        return picture
    }

    fun read(): Bitmap = read(photo)

    private fun read(file: File) = readPhoto(ImageDecoder.createSource(file), toDraw = true) { it.within(PAGE) }

    /** A new name each time: WhatsApp may still read the last one. */
    fun write(
        page: Bitmap,
        name: String,
    ): File {
        ready.mkdirs()
        val file = File(ready, name)
        file.outputStream().use {
            if (!page.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it)) throw IOException("Cannot write")
        }
        return file
    }

    fun clear() {
        folder.deleteRecursively()
    }
}

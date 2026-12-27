package com.wakit.app.share

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns
import androidx.annotation.RequiresApi
import java.io.File
import java.io.IOException
import java.io.InputStream

private const val ALBUM = "WAKit"

class AlbumFile(
    val link: String,
    val name: String,
    val isVideo: Boolean,
    val added: Long,
)

/** The WAKit album in the gallery: Movies/WAKit and Pictures/WAKit. */
class Album(
    private val files: ContentResolver,
) {
    /** A file is in the gallery only when all of it is there. */
    fun add(
        name: String,
        mime: String,
        open: () -> InputStream,
    ): Uri {
        val isVideo = mime.startsWith("video/")
        val row = if (Build.VERSION.SDK_INT >= 29) newRow(name, mime, isVideo) else oldRow(name, mime, isVideo)
        try {
            val uri = files.insert(collection(isVideo), row) ?: throw IOException("No gallery")
            try {
                val out = files.openOutputStream(uri) ?: throw IOException("Cannot write")
                out.use { to -> open().use { it.copyTo(to) } }
                if (Build.VERSION.SDK_INT >= 29) {
                    files.update(uri, ContentValues().apply { put(MediaColumns.IS_PENDING, 0) }, null, null)
                }
                return uri
            } catch (e: Throwable) {
                // why: whatever went wrong, half a file may not stay
                remove(uri)
                throw e
            }
        } catch (e: RuntimeException) {
            throw IOException(e)
        }
    }

    fun remove(uri: Uri) {
        files.delete(uri, null, null)
    }

    /** What this app saved with a name that starts so, the newest first. Other photos are never asked for. */
    fun list(start: String): List<AlbumFile> =
        listOf(false, true).flatMap { list(start, isVideo = it) }.sortedByDescending { it.added }

    private fun list(
        start: String,
        isVideo: Boolean,
    ): List<AlbumFile> {
        val columns = arrayOf(MediaColumns._ID, MediaColumns.DISPLAY_NAME, MediaColumns.DATE_ADDED)
        val where = "${MediaColumns.DISPLAY_NAME} LIKE ?"
        return try {
            files.query(collection(isVideo), columns, where, arrayOf("$start%"), null)?.use { row ->
                generateSequence { row.takeIf { it.moveToNext() } }
                    .map {
                        val link = ContentUris.withAppendedId(collection(isVideo), it.getLong(0)).toString()
                        AlbumFile(link, it.getString(1).orEmpty(), isVideo, it.getLong(2) * 1_000)
                    }.toList()
            }
        } catch (_: SecurityException) {
            null // Android 9 before the person allowed it. Nothing was saved then
        }.orEmpty()
    }

    private fun collection(isVideo: Boolean) =
        if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI

    private fun folder(isVideo: Boolean) = if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES

    @RequiresApi(29)
    private fun newRow(
        name: String,
        mime: String,
        isVideo: Boolean,
    ) = row(name, mime).apply {
        put(MediaColumns.RELATIVE_PATH, "${folder(isVideo)}/$ALBUM")
        put(MediaColumns.IS_PENDING, 1)
    }

    @Suppress("DEPRECATION") // Android 9 knows only paths
    private fun oldRow(
        name: String,
        mime: String,
        isVideo: Boolean,
    ): ContentValues {
        val album = File(Environment.getExternalStoragePublicDirectory(folder(isVideo)), ALBUM)
        if (!album.isDirectory && !album.mkdirs()) throw IOException("No album")
        return row(name, mime).apply { put(MediaColumns.DATA, File(album, name).path) }
    }

    private fun row(
        name: String,
        mime: String,
    ) = ContentValues().apply {
        put(MediaColumns.DISPLAY_NAME, name)
        put(MediaColumns.MIME_TYPE, mime)
    }
}

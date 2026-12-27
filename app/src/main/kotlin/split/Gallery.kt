package com.wakit.app.split

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val ALBUM = "WAKit"

/** Saves the parts to Movies/WAKit. All of them, or none. */
class Gallery(
    private val files: ContentResolver,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) : PartSaver {
    override suspend fun save(parts: List<File>) =
        withContext(io) {
            val time = DateTimeFormatter.ofPattern("yyyy-MM-dd HH.mm.ss", Locale.ROOT).format(now())
            val added = mutableListOf<Uri>()
            try {
                parts.forEachIndexed { index, part ->
                    saveOne(part, "$ALBUM $time %03d.mp4".format(Locale.ROOT, index + 1), added)
                }
            } catch (e: Throwable) {
                // why: whatever went wrong, half of the parts may not stay
                added.forEach { files.delete(it, null, null) }
                throw if (e is SecurityException) IOException(e) else e
            }
        }

    private fun saveOne(
        part: File,
        name: String,
        added: MutableList<Uri>,
    ) {
        val row = if (Build.VERSION.SDK_INT >= 29) newRow(name) else oldRow(name)
        val uri = files.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, row) ?: throw IOException("No gallery")
        added += uri
        val out = files.openOutputStream(uri) ?: throw IOException("Cannot write")
        out.use { to -> part.inputStream().use { it.copyTo(to) } }
        if (Build.VERSION.SDK_INT >= 29) {
            files.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        }
    }

    @RequiresApi(29)
    private fun newRow(name: String) =
        row(name).apply {
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/$ALBUM")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

    @Suppress("DEPRECATION") // Android 9 knows only paths
    private fun oldRow(name: String): ContentValues {
        val album = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), ALBUM)
        if (!album.isDirectory && !album.mkdirs()) throw IOException("No album")
        return row(name).apply { put(MediaStore.MediaColumns.DATA, File(album, name).path) }
    }

    private fun row(name: String) =
        ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
        }
}

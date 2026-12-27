package com.wakit.app.split

import android.net.Uri
import com.wakit.app.share.Album
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Saves the parts to Movies/WAKit. All of them, or none. */
class Gallery(
    private val album: Album,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) : PartSaver {
    override suspend fun save(parts: List<File>) =
        withContext(io) {
            val time = DateTimeFormatter.ofPattern("yyyy-MM-dd HH.mm.ss", Locale.ROOT).format(now())
            val added = mutableListOf<Uri>()
            try {
                parts.forEachIndexed { index, part ->
                    val name = "WAKit $time %03d.mp4".format(Locale.ROOT, index + 1)
                    added += album.add(name, "video/mp4", part::inputStream)
                }
            } catch (e: Throwable) {
                // why: whatever went wrong, half of the parts may not stay
                added.forEach(album::remove)
                throw e
            }
        }
}

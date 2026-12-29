package com.wakit.app.clean

import android.content.ContentResolver
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.core.graphics.scale
import androidx.core.net.toUri
import java.io.IOException

/**
 * A video is junk when two of its pictures say the same kind. Motion blurs a single picture, so blur is no vote, and
 * one picture is never enough: a video that is too short to give two is left alone.
 */
internal fun videoJunk(marks: List<Junk?>): Junk? {
    if (marks.size < 2) return null
    return Junk.entries.firstOrNull { kind -> kind != Junk.BLURRY && marks.count { it == kind } >= 2 }
}

/** A video the model can be asked about: the folder says video, and Android can read it as one. */
internal val WhatsAppFile.isVideoToLookAt
    get() = kind == Kind.VIDEOS && mime.startsWith("video/") && size > 0

/**
 * The first picture of a video, the middle one and the last, small enough for the model. Empty when Android cannot
 * read it: a file that is still being written, a broken one, or no access any more. Then the next look tries again.
 */
fun ContentResolver.videoFrames(file: WhatsAppFile): List<Bitmap> {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(this, file.link.toUri())
        val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0
        if (ms <= 0) {
            emptyList() // still being written, or not a video at all
        } else {
            listOf(0L, ms / 2, ms - 1)
                .distinct()
                .mapNotNull { at -> retriever.getFrameAtTime(at * 1_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) }
                .map { it.scale(LOOK_PX, LOOK_PX) }
        }
    } catch (_: IOException) {
        emptyList()
    } catch (_: RuntimeException) {
        emptyList() // not a video, or no access any more
    } finally {
        retriever.release()
    }
}

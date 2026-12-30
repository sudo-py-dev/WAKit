package com.wakit.app.clean

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaMetadataRetriever.OPTION_CLOSEST
import android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC
import androidx.core.graphics.scale
import androidx.core.net.toUri
import java.io.IOException

/** Where a video is looked at. Not at its ends: many junk videos start and end in black. */
private val MOMENTS = listOf(0.1, 0.3, 0.5, 0.7, 0.9)

/** So sure of all the pictures together. Lower than for a photo, because they say it together. */
private const val VIDEO_SURE = 0.65f

/** A shorter video can have only one picture that is read quickly, so there the exact ones are read. */
private const val SHORT_MS = 10_000

/** Twice what the model sees, so nothing is lost when a wide picture is squeezed into its square. */
private const val READ_PX = LOOK_PX * 2

/**
 * What [shares] of its pictures say together. A null share is a black or empty picture and says nothing. One picture
 * is never enough. Motion blurs a picture, so blur is not asked at all.
 */
internal fun videoJunk(shares: List<List<Float>?>): Junk? {
    val seen = shares.filterNotNull()
    if (seen.size < 2) return null
    return junkOf(seen.first().indices.map { kind -> seen.map { it[kind] }.average().toFloat() }, VIDEO_SURE)
}

/** A video the model can be asked about: the folder says video, and Android can read it as one. */
internal val WhatsAppFile.isVideoToLookAt
    get() = kind == Kind.VIDEOS && mime.startsWith("video/") && size > 0

/**
 * Some pictures from all over the video, small enough for the model. Empty when Android cannot
 * read it: a file that is still being written, a broken one, or no access any more. Then the next look tries again.
 */
fun Context.videoFrames(file: WhatsAppFile): List<Bitmap> {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(this, file.link.toUri())
        val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0
        if (ms <= 0) {
            emptyList() // still being written, or not a video at all
        } else {
            val way = if (ms < SHORT_MS) OPTION_CLOSEST else OPTION_CLOSEST_SYNC
            MOMENTS
                .mapNotNull { retriever.getScaledFrameAtTime((ms * it * 1_000).toLong(), way, READ_PX, READ_PX) }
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

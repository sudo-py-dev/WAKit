package com.wakit.app.split

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

/** `MediaMetadataRetriever` can be closed by `use` only from Android 10. */
internal inline fun <T> MediaMetadataRetriever.use(block: (MediaMetadataRetriever) -> T): T =
    try {
        block(this)
    } finally {
        release()
    }

internal fun MediaMetadataRetriever.number(key: Int): Long? = extractMetadata(key)?.toLongOrNull()

/** Only a file from another app. Our own private files are never opened by somebody else's link. */
fun isFromOutside(
    uri: Uri,
    ownProvider: String,
) = uri.scheme == ContentResolver.SCHEME_CONTENT && uri.host != ownProvider

/** Looks into the video that the person chose, and makes sure that the app can read it again later. */
class VideoFiles(
    private val context: Context,
    private val copies: File,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val frames = io.limitedParallelism(2) // why: each open video needs a lot of memory

    suspend fun open(uri: Uri): Video =
        withContext(io) {
            if (!isFromOutside(uri, "${context.packageName}.files")) throw SplitException(Problem.NOT_A_VIDEO)
            val found = read(uri)
            val lasting = if (canKeep(uri)) uri else copy(uri)
            copies.listFiles()?.filter { it.toUri() != lasting }?.forEach { it.delete() }
            forgetOthers(lasting)
            found.copy(uri = lasting.toString())
        }

    /** Android keeps only some hundred of these, and the app needs just the newest. Folders are not touched. */
    private fun forgetOthers(kept: Uri) {
        val files = context.contentResolver
        files.persistedUriPermissions
            .map { it.uri }
            .filter { it != kept && !DocumentsContract.isTreeUri(it) }
            .forEach { files.releasePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    /** False when it was deleted, or Android took the access back. */
    suspend fun canRead(video: Video): Boolean =
        withContext(io) {
            try {
                context.contentResolver.openAssetFileDescriptor(video.uri.toUri(), "r")?.use { true } == true
            } catch (_: IOException) {
                false
            } catch (_: RuntimeException) {
                false // no access any more
            }
        }

    /** The picture at this moment, about [px] wide. Null when the video has none there. */
    suspend fun frame(
        uri: String,
        atMs: Long,
        px: Int,
    ): Bitmap? =
        withContext(frames) {
            try {
                MediaMetadataRetriever().use {
                    it.setDataSource(context, uri.toUri())
                    it.getScaledFrameAtTime(atMs * 1_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, px, px)
                }
            } catch (_: RuntimeException) {
                // broken or gone. The screen shows an icon
                null
            } catch (_: IOException) {
                null
            }
        }

    private fun read(uri: Uri): Video =
        try {
            MediaMetadataRetriever().use {
                it.setDataSource(context, uri)
                val length = it.number(MediaMetadataRetriever.METADATA_KEY_DURATION) ?: 0
                val width = it.number(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toInt() ?: 0
                val height = it.number(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toInt() ?: 0
                if (length <= 0 || width <= 0 || height <= 0) throw SplitException(Problem.NOT_A_VIDEO)
                Video(uri.toString(), length, VideoSize(width, height))
            }
        } catch (e: SecurityException) {
            throw SplitException(Problem.VIDEO_GONE, e)
        } catch (e: RuntimeException) {
            // Android's answer for a file that is not a video
            throw SplitException(Problem.NOT_A_VIDEO, e)
        }

    /** A video from the picker can be read again after a restart. A shared one can not. */
    private fun canKeep(uri: Uri): Boolean =
        try {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            true
        } catch (_: SecurityException) {
            false
        }

    private suspend fun copy(uri: Uri): Uri {
        copies.mkdirs()
        val copy = File(copies, "${UUID.randomUUID()}.mp4")
        try {
            val input = context.contentResolver.openInputStream(uri) ?: throw SplitException(Problem.VIDEO_GONE)
            input.use { from ->
                copy.outputStream().use { to ->
                    val block = ByteArray(BLOCK)
                    generateSequence { from.read(block).takeIf { it >= 0 } }.forEach {
                        currentCoroutineContext().ensureActive()
                        to.write(block, 0, it)
                    }
                }
            }
            return copy.toUri()
        } catch (e: IOException) {
            copy.delete()
            throw SplitException(if (copies.usableSpace < LITTLE_SPACE) Problem.NO_SPACE else Problem.VIDEO_GONE, e)
        } catch (e: Throwable) {
            // why: also when cancelled, half a copy may not stay
            copy.delete()
            throw e
        }
    }

    private companion object {
        const val BLOCK = 256 * 1024
        const val LITTLE_SPACE = 50L * 1024 * 1024
    }
}

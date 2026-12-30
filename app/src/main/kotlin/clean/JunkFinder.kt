package com.wakit.app.clean

import android.graphics.Bitmap
import com.wakit.app.work.Steps
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/** So many photos are read at a time, and then looked at one by one. */
private const val AT_A_TIME = 8

/** The mark of a photo that was looked at and is not junk. */
private const val FINE = "-"

/** Says what is on a photo. Null is a photo to keep. */
interface Eye : AutoCloseable {
    fun look(photo: Bitmap): Junk?

    /** How much of a video's picture is a card, a screenshot, and a photo to keep. Null when it is empty. */
    fun shares(picture: Bitmap): List<Float>?

    override fun close() = Unit
}

/** Looks at photos on the phone. Nothing is deleted or chosen here. */
class JunkFinder(
    private val io: CoroutineDispatcher,
    private val read: (WhatsAppFile) -> Bitmap?,
    private val frames: (WhatsAppFile) -> List<Bitmap> = { emptyList() },
    private val eye: () -> Eye,
) {
    /** What is known already, without looking at any photo. */
    fun known(
        files: List<WhatsAppFile>,
        memory: Memory,
    ): Map<String, Junk> =
        files
            .mapNotNull { file ->
                val mark = memory.prints[file.lookKey]
                Junk.entries.find { it.name == mark }?.let { file.id to it }
            }.toMap()

    /** So the next look starts from nothing. */
    fun forget(
        files: List<WhatsAppFile>,
        memory: Memory,
    ) = files.forEach { memory.prints.remove(it.lookKey) }

    /**
     * Each file is looked at only once: what was found stays in [memory]. The oldest are first. Videos are looked at
     * through some pictures of each, and only when the person asked for them.
     */
    suspend fun look(
        files: List<WhatsAppFile>,
        memory: Memory,
        onStep: (Steps) -> Unit,
        lookVideos: Boolean = false,
    ) {
        val photos = files.filter { it.kind == Kind.PHOTOS && it.mime.startsWith("image/") }
        val videos = if (lookVideos) files.filter { it.isVideoToLookAt } else emptyList()
        val all = photos + videos
        val new = all.filter { !memory.prints.containsKey(it.lookKey) }.sortedBy { it.changed }
        if (new.isEmpty()) return
        withContext(io) {
            eye().use { eye ->
                onStep(Steps(all.size - new.size, all.size))
                new.chunked(AT_A_TIME).fold(all.size - new.size) { before, some ->
                    // The pictures are read side by side, which is the slow part. The model is asked one at a time:
                    // it holds one set of buffers, and two questions at once fill them twice.
                    val reads = coroutineScope { some.map { async { readFor(it) } }.awaitAll() }
                    // One that cannot be opened is never called junk, and is tried again next time
                    some.zip(reads).forEach { (file, read) ->
                        markOf(read, eye)?.let { memory.prints[file.lookKey] = it }
                    }
                    (before + some.size).also { onStep(Steps(it, all.size)) }
                }
            }
        }
    }

    /** What is on the file, read without the model, so the slow part can go side by side. */
    private sealed interface Read {
        class Picture(
            val picture: Bitmap,
        ) : Read

        class Frames(
            val pictures: List<Bitmap>,
        ) : Read

        /** Not now: still being written, broken, or no access any more. */
        data object Broken : Read
    }

    private fun readFor(file: WhatsAppFile): Read =
        if (file.isVideoToLookAt) {
            frames(file).takeIf { it.isNotEmpty() }?.let { Read.Frames(it) } ?: Read.Broken
        } else {
            read(file)?.let { Read.Picture(it) } ?: Read.Broken
        }

    /** What to keep for [read], or null when it could not be looked at now. */
    private fun markOf(
        read: Read,
        eye: Eye,
    ): String? =
        when (read) {
            Read.Broken -> null
            is Read.Picture -> eye.look(read.picture)?.name ?: FINE
            is Read.Frames -> videoJunk(read.pictures.map(eye::shares))?.name ?: FINE
        }
}

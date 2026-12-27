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

    override fun close() = Unit
}

/** Looks at photos on the phone. Nothing is deleted or chosen here. */
class JunkFinder(
    private val io: CoroutineDispatcher,
    private val read: (WhatsAppFile) -> Bitmap?,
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

    /** Each photo is looked at only once: what was found stays in [memory]. The oldest are first. */
    suspend fun look(
        files: List<WhatsAppFile>,
        memory: Memory,
        onStep: (Steps) -> Unit,
    ) {
        val photos = files.filter { it.kind == Kind.PHOTOS && it.mime.startsWith("image/") }
        val new = photos.filter { !memory.prints.containsKey(it.lookKey) }.sortedBy { it.changed }
        if (new.isEmpty()) return
        withContext(io) {
            eye().use { eye ->
                onStep(Steps(photos.size - new.size, photos.size))
                new.chunked(AT_A_TIME).fold(photos.size - new.size) { before, some ->
                    val pictures = coroutineScope { some.map { async { read(it) } }.awaitAll() }
                    // One that cannot be opened is never called junk, and is tried again next time
                    some.zip(pictures).forEach { (file, picture) ->
                        if (picture != null) memory.prints[file.lookKey] = eye.look(picture)?.name ?: FINE
                    }
                    (before + some.size).also { onStep(Steps(it, photos.size)) }
                }
            }
        }
    }
}

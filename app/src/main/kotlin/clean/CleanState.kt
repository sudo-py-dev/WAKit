package com.wakit.app.clean

import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp

/** One list of files to look through. */
enum class Shelf(
    val kind: Kind? = null,
) {
    VIDEOS(Kind.VIDEOS),
    PHOTOS(Kind.PHOTOS),
    VOICE(Kind.VOICE),
    DOCUMENTS(Kind.DOCUMENTS),
    COPIES,
    BIGGEST,
}

/** What a move did, told once. [batch] can be undone. */
data class Moved(
    val count: Int,
    val failed: Int,
    val toBin: Boolean,
    val batch: Long? = null,
)

data class Moving(
    val done: Int,
    val total: Int,
)

data class CleanState(
    val app: WhatsApp,
    val stage: Stage = Stage.LOOKING,
    val files: List<WhatsAppFile> = emptyList(),
    /** Null while the app still compares. The oldest of each group is first. */
    val copies: List<List<WhatsAppFile>>? = null,
    val bin: List<BinFile> = emptyList(),
    val chosen: Set<String> = emptySet(),
    /** The first look at these files still goes on, so the numbers grow. */
    val isCounting: Boolean = false,
    val moving: Moving? = null,
    val moved: Moved? = null,
) {
    fun on(shelf: Shelf): List<WhatsAppFile> =
        when (shelf) {
            Shelf.COPIES -> copies.orEmpty().flatten()
            Shelf.BIGGEST -> files.sortedByDescending { it.size }.take(BIGGEST)
            else -> files.filter { it.kind == shelf.kind }.sortedByDescending { it.size }
        }

    /** Everything but the oldest of each group. Only these can go without losing anything. */
    val extraCopies by lazy { copies.orEmpty().flatMap { it.drop(1) } }

    /** Without files that are not there any more, so nothing is shown or counted twice. */
    fun without(ids: Set<String>): CleanState {
        val left = files.filter { it.id !in ids }
        val groups = copies?.map { group -> group.filter { it.id !in ids } }?.filter { it.size > 1 }
        return copy(files = left, copies = groups, chosen = chosen - ids)
    }

    private companion object {
        const val BIGGEST = 100
    }
}

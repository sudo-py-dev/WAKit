package com.wakit.app.sticker

import android.net.Uri
import com.wakit.app.work.Steps

enum class Source { PHOTOS, TELEGRAM }

/**
 * One chosen file, before it is in a pack. A photo has nothing [ready]: it becomes a sticker when it is added, so its
 * crop can be changed later. With a [why] it cannot be a sticker.
 */
data class Draft(
    val id: Int,
    val uri: Uri,
    val name: String,
    val ready: Converted? = null,
    val why: Why? = null,
) {
    val isMoving get() = ready?.isMoving == true
}

/** What goes into one pack. Null: a new one. */
data class Batch(
    val pack: Pack?,
    val drafts: List<Draft>,
)

/** All that was chosen. Nothing is in a pack until the person says so. */
data class Checking(
    val source: Source,
    val drafts: List<Draft> = emptyList(),
    val leftOut: Set<Int> = emptySet(),
    /** Null: a new pack. */
    val packId: String? = null,
    /** How far the looking is, or the adding. */
    val work: Steps? = null,
    val isAdding: Boolean = false,
) {
    val good get() = drafts.filter { it.why == null }
    val broken get() = drafts.filter { it.why != null }
    val chosen get() = good.filter { it.id !in leftOut }

    fun target(packs: List<Pack>?) = packs?.find { it.id == packId }

    /** WhatsApp wants a pack to be all moving or all still. The kind that the chosen pack takes is first. */
    fun kinds(packs: List<Pack>?): List<Boolean> {
        val pack = target(packs)?.takeIf { it.stickers.isNotEmpty() }
        val first = pack?.isAnimated ?: good.firstOrNull()?.isMoving ?: true
        return listOf(first, !first)
    }

    /** The chosen pack gets what fits. All else goes on in new packs, so nothing is refused. */
    fun batches(packs: List<Pack>?): List<Batch> {
        val target = target(packs)
        val (first, second) = kinds(packs).map { kind -> chosen.filter { it.isMoving == kind } }
        val room = target?.room ?: 0
        val fresh = first.drop(room).chunked(MOST_STICKERS) + second.chunked(MOST_STICKERS)
        return (listOf(Batch(target, first.take(room))) + fresh.map { Batch(null, it) })
            .filter { it.drafts.isNotEmpty() }
    }
}

package com.wakit.app.clean

import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp
import com.wakit.app.work.Steps

/** One list of files to look through. */
enum class Shelf(
    val kind: Kind? = null,
    val junk: Junk? = null,
) {
    VIDEOS(Kind.VIDEOS),
    PHOTOS(Kind.PHOTOS),
    VOICE(Kind.VOICE),
    DOCUMENTS(Kind.DOCUMENTS),
    STICKERS(Kind.STICKERS),
    OLD_VIDEOS(junk = Junk.VIDEOS),
    OLD_CARDS(junk = Junk.CARDS),
    OLD_SCREENSHOTS(junk = Junk.SCREENSHOTS),
    OLD_BLURRY(junk = Junk.BLURRY),
    OLD_STICKERS(junk = Junk.STICKERS),
    COPIES,
    BIGGEST,
    ;

    /** Better known by their pictures than by their names. */
    val isPictures get() = junk != null || kind == Kind.VIDEOS || kind == Kind.PHOTOS || kind == Kind.STICKERS
}

/** Where files go. */
enum class Target { BIN, BACK, GONE }

/** What a move did, told once. [batch] can be undone. */
data class Moved(
    val count: Int,
    val failed: Int,
    val to: Target,
    val batch: Long? = null,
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
    val moving: Steps? = null,
    /** The files that move now leave the bin for good. */
    val isDeleting: Boolean = false,
    val moved: Moved? = null,
    /** What the photos that were looked at seem to be, by their id. */
    val junk: Map<String, Junk> = emptyMap(),
    /** Junk is at least so old: [months], which means from before the moment [before]. */
    val months: Int = 3,
    /** Videos are looked at too, through some pictures of each. On unless the person turned it off in Settings. */
    val junkVideos: Boolean = true,
    val before: Long = 0,
    /** The photos that are being looked at. */
    val search: Steps? = null,
    val isSearchStopped: Boolean = false,
) {
    fun on(shelf: Shelf): List<WhatsAppFile> =
        when (shelf) {
            Shelf.COPIES -> copies.orEmpty().flatten()
            Shelf.BIGGEST -> files.sortedByDescending { it.size }.take(BIGGEST)
            else ->
                files
                    .filter { if (shelf.junk == null) it.kind == shelf.kind else isOld(it, shelf.junk) }
                    .sortedByDescending { it.changed } // the newest first, as people look for what came today
        }

    /** A video is on its own shelf, so the same video is not counted twice. */
    private fun isOld(
        file: WhatsAppFile,
        kind: Junk,
    ): Boolean {
        if (file.changed !in 1..<before) return false
        val mark = if (file.kind == Kind.STICKERS) Junk.STICKERS else junk[file.id] ?: return false
        return if (file.kind == Kind.VIDEOS) kind == Junk.VIDEOS else kind == mark
    }

    /** Everything but the oldest of each group. Only these can go without losing anything. */
    val extraCopies by lazy { copies.orEmpty().flatMap { it.drop(1) } }

    /** Nothing is known of the files, and what the person was told or chose for all apps stays. */
    fun startingWith(
        app: WhatsApp,
        stage: Stage = Stage.LOOKING,
    ) = CleanState(app, stage, moved = moved, months = months, before = before)

    /** Without files that are not there any more, so nothing is shown or counted twice. */
    fun without(ids: Set<String>): CleanState {
        val left = files.filter { it.id !in ids }
        val groups = copies?.map { group -> group.filter { it.id !in ids } }?.filter { it.size > 1 }
        return copy(files = left, copies = groups, bin = bin.filter { it.file.id !in ids }, chosen = chosen - ids)
    }

    /** After a move of the files [ids]. Those that a stop left stay chosen, so one press goes on. */
    fun after(
        moved: Moved,
        ids: List<String>,
        intoBin: List<BinFile> = emptyList(),
    ): CleanState {
        val next = without(if (moved.failed == 0) ids.take(moved.count).toSet() else emptySet())
        return next.copy(
            bin = (next.bin + intoBin).sortedByDescending { it.batch },
            chosen = ids.drop(moved.count + moved.failed).toSet(),
            moving = null,
            isDeleting = false,
            moved = moved.takeIf { it.count + it.failed > 0 },
        )
    }

    private companion object {
        const val BIGGEST = 100
    }
}

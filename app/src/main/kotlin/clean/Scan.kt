package com.wakit.app.clean

import com.wakit.app.folder.Entry
import com.wakit.app.folder.FileTree
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException

/** A folder that changed less than this ago can change again in the same moment, so it is read again next time. */
private const val SETTLED_MS = 5_000L
private const val UNSURE = -1L
private const val GROW_MS = 400L

/**
 * All files that can be cleaned. Hidden ones, statuses and the bin are not among them. Several folders are read at a
 * time, and those that did not change since [memory] are not read at all. [onMore] gets what is found on the way.
 */
suspend fun FileTree.scan(
    memory: Memory = Memory(File("")),
    now: Long = System.currentTimeMillis(),
    onMore: () -> Unit = {},
): List<WhatsAppFile> =
    coroutineScope {
        val found =
            list(root)
                .filter { it.isFolder && kindOf(it.name) != null }
                .map { async { look(it.id, "${it.name}/", memory, now, onMore) } }
                .awaitAll()
                .flatten()
        memory.folders.keys.retainAll(found.mapTo(HashSet()) { it.id })
        memory.isWhole = true
        found.flatMap { it.files }
    }

/** The same, and [onKnown] gets the growing list a few times each second, until the first whole look is done. */
suspend fun FileTree.scanAndTell(
    memory: Memory,
    now: Long,
    onKnown: (List<WhatsAppFile>) -> Unit,
): List<WhatsAppFile> =
    coroutineScope {
        val growing =
            if (memory.isWhole) {
                null
            } else {
                launch {
                    while (true) {
                        delay(GROW_MS)
                        onKnown(memory.files)
                    }
                }
            }
        scan(memory, now).also { growing?.cancelAndJoin() }
    }

/** A folder and all that is in it. One that went away meanwhile is simply not there. */
private suspend fun FileTree.look(
    id: String,
    path: String,
    memory: Memory,
    now: Long,
    onMore: () -> Unit,
): List<Folder> {
    currentCoroutineContext().ensureActive()
    val folder =
        try {
            // The time comes first: what changes during the reading is then seen next time
            val changed = changed(id)
            memory.folders[id]?.takeIf { it.changed == changed && changed != UNSURE } ?: read(id, path, changed, now)
        } catch (_: IOException) {
            memory.folders.remove(id)
            return emptyList()
        }
    if (memory.folders.put(id, folder) !== folder) onMore()
    return coroutineScope {
        val inside = folder.folders.map { (id, name) -> async { look(id, "$path$name/", memory, now, onMore) } }
        listOf(folder) + inside.awaitAll().flatten()
    }
}

private fun FileTree.read(
    id: String,
    path: String,
    changed: Long,
    now: Long,
): Folder {
    val (folders, files) = list(id).filter { !it.name.startsWith('.') }.partition { it.isFolder }
    val isSettled = changed > 0 && now - changed >= SETTLED_MS
    return Folder(
        id,
        if (isSettled) changed else UNSURE,
        files.map { fileOf(it, id, path) },
        folders.map { it.id to it.name },
    )
}

private fun FileTree.fileOf(
    entry: Entry,
    parent: String,
    path: String,
) = WhatsAppFile(entry.id, parent, path + entry.name, entry.size, entry.changed, entry.mime, link(entry.id))

/** Every file under [folder], always read again. */
internal suspend fun FileTree.filesIn(folder: String): List<WhatsAppFile> =
    look(folder, "", Memory(File("")), 0) {}.flatMap { it.files }

/** The files, and the bin without what is too old. */
internal suspend fun FileTree.readAll(
    memory: Memory,
    now: () -> Long,
    onKnown: (List<WhatsAppFile>) -> Unit,
): Pair<List<WhatsAppFile>, List<BinFile>> {
    val files = scanAndTell(memory, now(), onKnown)
    val bin = Bin(this, now = now)
    bin.removeOld()
    return files to bin.files()
}

/** Null when the folder is gone, or access was taken back. */
internal suspend fun <T> orNull(block: suspend () -> T?): T? =
    try {
        block()
    } catch (_: IOException) {
        null
    }

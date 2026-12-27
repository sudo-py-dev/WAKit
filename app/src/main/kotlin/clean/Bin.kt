package com.wakit.app.clean

import com.wakit.app.folder.FileTree
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.IOException
import java.util.concurrent.TimeUnit

/** A file in the bin. [batch] is the moment when it was moved there, together with others. */
data class BinFile(
    val file: WhatsAppFile,
    val batch: Long,
) {
    fun daysLeft(now: Long) = (Bin.KEEP_DAYS - TimeUnit.MILLISECONDS.toDays(now - batch)).coerceIn(0, Bin.KEEP_DAYS)
}

/**
 * The bin is a hidden folder inside WhatsApp's own, so moving a file needs no space.
 * Each file keeps its path in there: `.WAKit bin/1700000000000/WhatsApp Images/Sent/photo.jpg`.
 * So there is no list beside it that could be lost, and a stop halfway leaves every file in one of two known places.
 */
class Bin(
    private val tree: FileTree,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** Gives the batch, and how many files it has. Files that are gone or refuse are left out. */
    suspend fun put(
        files: List<WhatsAppFile>,
        onMoved: (Int) -> Unit = {},
    ): Pair<Long, Int> {
        val batches = tree.list(folder(tree.root, NAME)).map { it.name }.toSet()
        val batch = generateSequence(now()) { it + 1 }.first { "$it" !in batches }
        val target = tree.makeFolder(folder(tree.root, NAME), "$batch")
        return batch to moveAll(files, target, onMoved)
    }

    suspend fun files(): List<BinFile> =
        batches()
            .flatMap { (time, id) ->
                tree.filesIn(id, "").map { BinFile(it, time) }
            }.sortedByDescending { it.batch }

    /** Back to where they were. A file whose name is taken by now stays in the bin. */
    suspend fun putBack(
        files: List<BinFile>,
        onMoved: (Int) -> Unit = {},
    ): Int {
        val count = moveAll(files.map { it.file }, tree.root, onMoved)
        removeEmpty(files.map { it.batch }.toSet())
        return count
    }

    suspend fun empty() = remove { true }

    /** A batch from the future means that the clock was changed. It stays. */
    suspend fun removeOld() = remove { now() - it >= TimeUnit.DAYS.toMillis(KEEP_DAYS) }

    private suspend fun remove(isOld: (Long) -> Boolean) =
        batches().filter { isOld(it.first) }.forEach { (_, id) ->
            currentCoroutineContext().ensureActive()
            tree.delete(id)
        }

    /** Looks again before it removes. When the look fails, nothing is removed. */
    private suspend fun removeEmpty(times: Set<Long>) =
        batches().filter { it.first in times }.forEach { (_, id) -> if (isEmpty(id)) tree.delete(id) }

    private fun isEmpty(folder: String): Boolean = tree.list(folder).all { it.isFolder && isEmpty(it.id) }

    private fun batches(): List<Pair<Long, String>> {
        val bin = tree.list(tree.root).find { it.isFolder && it.name == NAME } ?: return emptyList()
        return tree.list(bin.id).filter { it.isFolder }.mapNotNull { entry ->
            entry.name.toLongOrNull()?.let {
                it to
                    entry.id
            }
        }
    }

    private suspend fun moveAll(
        files: List<WhatsAppFile>,
        target: String,
        onMoved: (Int) -> Unit,
    ): Int {
        val folders = mutableMapOf<String, String>()
        return files.withIndex().count { (index, file) ->
            currentCoroutineContext().ensureActive()
            try {
                val path = file.path.substringBeforeLast('/', "")
                val to = folders.getOrPut(path) { path.split('/').fold(target, ::folder) }
                tree.move(file.id, file.parent, to)
                true
            } catch (_: IOException) {
                false
            } finally {
                onMoved(index + 1)
            }
        }
    }

    /** The folder with this name, made when it is not there. */
    private fun folder(
        parent: String,
        name: String,
    ): String = tree.list(parent).find { it.isFolder && it.name == name }?.id ?: tree.makeFolder(parent, name)

    companion object {
        const val NAME = ".WAKit bin"
        const val KEEP_DAYS = 7L
    }
}

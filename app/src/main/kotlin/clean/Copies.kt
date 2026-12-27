package com.wakit.app.clean

import com.wakit.app.folder.FileTree
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

private const val BLOCK = 64 * 1024
private const val ALL = Long.MAX_VALUE

/**
 * Files that are the same, byte for byte. The oldest is first in each group: that is the one to keep.
 * Only files of the same size are read, and only those with the same start are read to the end. What was read once is
 * in [memory], so the next time takes a moment.
 */
suspend fun FileTree.copiesAmong(
    files: List<WhatsAppFile>,
    memory: Memory = Memory(File("")),
): List<List<WhatsAppFile>> {
    val sameSize =
        files
            .filter { it.size > 0 }
            .groupBy { it.size }
            .values
            .filter { it.size > 1 }
    val sameStart =
        sameSize.flatten().sameBy { file ->
            memory.prints.getOrMake(file.startKey) { print(file, BLOCK.toLong()) }?.let { file.size to it }
        }
    val (short, long) = sameStart.partition { it.first().size <= BLOCK }
    val same =
        long.flatten().sameBy { file ->
            memory.prints.getOrMake(file.wholeKey) { print(file, ALL) }?.let { file.size to it }
        }
    return (short + same)
        .map { group -> group.sortedWith(compareBy({ it.changed }, { it.path })) }
        .sortedByDescending { it.first().size }
}

private suspend fun ConcurrentHashMap<String, String>.getOrMake(
    key: String,
    make: suspend () -> String?,
): String? = this[key] ?: make()?.also { put(key, it) }

/** Several files at a time, as many as the thread pool allows. */
private suspend fun <K : Any> List<WhatsAppFile>.sameBy(key: suspend (WhatsAppFile) -> K?): List<List<WhatsAppFile>> =
    coroutineScope {
        map { file -> async { key(file)?.let { it to file } } }
            .awaitAll()
            .filterNotNull()
            .groupBy({ it.first }, { it.second })
            .values
            .filter { it.size > 1 }
    }

/** The fingerprint of the first [limit] bytes. Null when the file cannot be read, so it never looks like a copy. */
private suspend fun FileTree.print(
    file: WhatsAppFile,
    limit: Long,
): String? =
    try {
        val digest = MessageDigest.getInstance("SHA-256")
        val block = ByteArray(BLOCK)
        open(file.id).use { input ->
            var left = limit // why: a plain read loop, for files of gigabytes
            while (left > 0) {
                currentCoroutineContext().ensureActive()
                val count = input.read(block, 0, minOf(left, BLOCK.toLong()).toInt())
                if (count < 0) break
                digest.update(block, 0, count)
                left -= count
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    } catch (_: IOException) {
        null
    }

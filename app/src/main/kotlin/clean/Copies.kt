package com.wakit.app.clean

import com.wakit.app.folder.FileTree
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.IOException
import java.security.MessageDigest

private const val BLOCK = 64 * 1024
private const val ALL = Long.MAX_VALUE

/**
 * Files that are the same, byte for byte. The oldest is first in each group: that is the one to keep.
 * Only files of the same size are read, and only those with the same start are read to the end.
 */
suspend fun FileTree.copiesAmong(files: List<WhatsAppFile>): List<List<WhatsAppFile>> =
    files
        .filter { it.size > 0 }
        .sameBy { it.size }
        .flatMap { group -> group.sameBy { print(it, BLOCK.toLong()) } }
        .flatMap { group -> if (group.first().size <= BLOCK) listOf(group) else group.sameBy { print(it, ALL) } }
        .map { group -> group.sortedWith(compareBy({ it.changed }, { it.path })) }
        .sortedByDescending { it.first().size }

private inline fun <K : Any> List<WhatsAppFile>.sameBy(key: (WhatsAppFile) -> K?): List<List<WhatsAppFile>> =
    mapNotNull { file -> key(file)?.let { it to file } }
        .groupBy({ it.first }, { it.second })
        .values
        .filter { it.size > 1 }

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

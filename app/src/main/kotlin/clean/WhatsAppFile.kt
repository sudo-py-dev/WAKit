package com.wakit.app.clean

import com.wakit.app.folder.Entry
import com.wakit.app.folder.FileTree
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.IOException

enum class Kind { VIDEOS, PHOTOS, VOICE, DOCUMENTS }

/** [path] starts in WhatsApp's media folder: `WhatsApp Images/Sent/photo.jpg`. */
data class WhatsAppFile(
    val id: String,
    val parent: String,
    val path: String,
    val size: Long,
    val changed: Long,
    val mime: String,
    val link: String,
) {
    val name get() = path.substringAfterLast('/')
    val kind get() = kindOf(path.substringBefore('/'))
}

/** Null for folders that are left alone, such as stickers and wallpapers. */
fun kindOf(folder: String): Kind? =
    when (folder.removePrefix("WhatsApp ").removePrefix("Business ")) {
        "Video", "Video Notes", "Animated Gifs" -> Kind.VIDEOS
        "Images" -> Kind.PHOTOS
        "Voice Notes", "Audio" -> Kind.VOICE
        "Documents" -> Kind.DOCUMENTS
        else -> null
    }

/** All files that can be cleaned. Hidden ones, statuses and the bin are not among them. */
suspend fun FileTree.scan(): List<WhatsAppFile> =
    list(root)
        .filter { it.isFolder && kindOf(it.name) != null }
        .flatMap { filesIn(it.id, "${it.name}/") }

/** Every file under [folder]. A folder that went away meanwhile is simply empty. */
internal suspend fun FileTree.filesIn(
    folder: String,
    path: String,
): List<WhatsAppFile> {
    currentCoroutineContext().ensureActive()
    val (folders, files) = listOrNothing(folder).filter { !it.name.startsWith('.') }.partition { it.isFolder }
    return files.map { WhatsAppFile(it.id, folder, path + it.name, it.size, it.changed, it.mime, link(it.id)) } +
        folders.flatMap { filesIn(it.id, "$path${it.name}/") }
}

private fun FileTree.listOrNothing(folder: String): List<Entry> =
    try {
        list(folder)
    } catch (_: IOException) {
        emptyList()
    }

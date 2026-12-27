package com.wakit.app.status

import com.wakit.app.folder.FileTree
import com.wakit.app.folder.Folders
import com.wakit.app.share.Album
import com.wakit.app.share.WhatsApp
import java.io.IOException
import java.util.Locale

private const val FOLDER = ".Statuses"

/** Saved ones start so. The rest is WhatsApp's own name, so the same status always has the same name. */
private const val SAVED = "Status "

data class Status(
    val link: String,
    val name: String,
    val isVideo: Boolean,
    val changed: Long,
    val isSaved: Boolean,
    /** For reading a new one. Saved ones are in the gallery. */
    val id: String = "",
) {
    val mime get() = if (isVideo) "video/mp4" else "image/jpeg"
}

data class FoundStatuses(
    val new: List<Status>,
    val saved: List<Status>,
)

/** Where statuses come from and go to. */
interface StatusSource {
    /** Null: no access to WhatsApp's folder. */
    fun find(app: WhatsApp): FoundStatuses?

    fun save(
        app: WhatsApp,
        status: Status,
    )
}

class WhatsAppStatuses(
    private val folders: Folders,
    private val album: Album,
) : StatusSource {
    override fun find(app: WhatsApp): FoundStatuses? {
        val tree = folders.find(app) ?: return null
        val saved =
            album.list(SAVED).map { Status(it.link, it.name.removePrefix(SAVED), it.isVideo, it.added, true) }
        return FoundStatuses(tree.statuses(saved.map { it.name }.toSet()), saved)
    }

    /** Looks again: saved already means one copy, and gone means an error. */
    override fun save(
        app: WhatsApp,
        status: Status,
    ) {
        if (album.list(SAVED + status.name).isNotEmpty()) return
        val tree = folders.find(app) ?: throw IOException("No access")
        album.add(SAVED + status.name, status.mime) { tree.open(status.id) }
    }
}

/** The statuses that WhatsApp keeps now, the newest first. */
internal fun FileTree.statuses(saved: Set<String>): List<Status> {
    val folder = list(root).find { it.isFolder && it.name == FOLDER } ?: return emptyList()
    return list(folder.id)
        .mapNotNull { file ->
            when (file.name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
                "jpg", "jpeg" -> false
                "mp4" -> true
                else -> null
            }?.let { Status(link(file.id), file.name, it, file.changed, file.name in saved, file.id) }
        }.sortedByDescending { it.changed }
}

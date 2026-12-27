package com.wakit.app.clean

enum class Kind { VIDEOS, PHOTOS, VOICE, DOCUMENTS, STICKERS }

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

/** Null for folders that are left alone, such as wallpapers and profile photos. */
fun kindOf(folder: String): Kind? =
    when (folder.removePrefix("WhatsApp ").removePrefix("Business ")) {
        "Video", "Video Notes", "Animated Gifs" -> Kind.VIDEOS
        "Images" -> Kind.PHOTOS
        "Voice Notes", "Audio" -> Kind.VOICE
        "Documents" -> Kind.DOCUMENTS
        "Stickers" -> Kind.STICKERS
        else -> null
    }

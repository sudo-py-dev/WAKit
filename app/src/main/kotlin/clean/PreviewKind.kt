package com.wakit.app.clean

/** How a file can be looked at without leaving the app. */
internal enum class PreviewKind { PICTURE, VIDEO, SOUND, PAGE, TEXT, OTHER }

private val TEXT_ENDINGS =
    listOf(".txt", ".log", ".csv", ".json", ".xml", ".md", ".html", ".htm", ".ini", ".vcf")

internal fun previewKindOf(
    mime: String,
    name: String,
): PreviewKind =
    when {
        mime.startsWith("image/") -> PreviewKind.PICTURE
        mime.startsWith("video/") -> PreviewKind.VIDEO
        mime.startsWith("audio/") -> PreviewKind.SOUND
        mime == "application/pdf" || name.endsWith(".pdf", ignoreCase = true) -> PreviewKind.PAGE
        mime.startsWith("text/") -> PreviewKind.TEXT
        TEXT_ENDINGS.any { name.endsWith(it, ignoreCase = true) } -> PreviewKind.TEXT
        else -> PreviewKind.OTHER
    }

internal val WhatsAppFile.previewKind get() = previewKindOf(mime, name)

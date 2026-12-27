package com.wakit.app.folder

import com.wakit.app.share.WhatsApp
import java.io.IOException
import java.io.InputStream

/** One file or folder, as Android describes it. */
data class Entry(
    val id: String,
    val name: String,
    val size: Long,
    val changed: Long,
    val mime: String,
    val isFolder: Boolean,
)

/** WhatsApp's media folder. Each call can throw an [IOException], because WhatsApp uses the same files. */
interface FileTree {
    val root: String

    fun list(folder: String): List<Entry>

    /** When something last came into this folder, or left it. */
    fun changed(folder: String): Long

    /** The address that other parts of Android understand. */
    fun link(id: String): String

    fun open(id: String): InputStream

    fun makeFolder(
        parent: String,
        name: String,
    ): String

    fun move(
        id: String,
        from: String,
        to: String,
    )

    fun delete(id: String)
}

/** Finds the folder that the person gave. Null means that there is no access now. */
fun interface Folders {
    fun find(app: WhatsApp): FileTree?
}

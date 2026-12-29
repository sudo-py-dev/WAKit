package com.wakit.app.folder

import java.io.File
import java.io.IOException

/** WhatsApp's folder as real files on this computer. It refuses the same things as Android does. */
class DiskTree(
    private val folder: File,
) : FileTree {
    val opened = mutableListOf<String>()
    val listed = mutableListOf<String>()

    /** Every folder that was asked whether it changed. A whole look asks each of them. */
    val asked = mutableListOf<String>()
    override val root: String = folder.path

    override fun list(folder: String) =
        (File(folder).listFiles() ?: throw IOException("gone")).sorted().also { listed += File(folder).name }.map {
            val mime = if (it.isDirectory) "folder" else mimeOf(it.extension)
            Entry(it.path, it.name, it.length(), it.lastModified(), mime, it.isDirectory)
        }

    override fun changed(folder: String) =
        File(folder).also { if (!it.exists()) throw IOException("gone") }.lastModified().also { asked += folder }

    override fun link(id: String) = "content://test$id"

    override fun open(id: String) = File(id).also { opened += it.name }.inputStream()

    override fun makeFolder(
        parent: String,
        name: String,
    ): String = File(parent, name).also { if (!it.mkdir()) throw IOException("exists") }.path

    override fun move(
        id: String,
        from: String,
        to: String,
    ) {
        val target = File(to, File(id).name)
        if (File(id).parent != from || target.exists() || !File(id).renameTo(target)) throw IOException("refused")
    }

    override fun delete(id: String) {
        if (!File(id).deleteRecursively()) throw IOException("refused")
    }

    fun write(
        path: String,
        text: String = path,
        changed: Long = 1_000_000,
    ) = File(folder, path).apply {
        parentFile?.mkdirs()
        writeText(text)
        setLastModified(changed)
    }

    fun has(path: String) = File(folder, path).exists()

    /** Every file and what is in it. Two of these are equal only when nothing was lost. */
    fun everything() = folder.walk().filter { it.isFile }.associate { it.relativeTo(folder).path to it.readText() }

    private fun mimeOf(ending: String) =
        when (ending) {
            "jpg" -> "image/jpeg"
            "mp4" -> "video/mp4"
            else -> "application/octet-stream"
        }
}

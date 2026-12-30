package com.wakit.app.clean

import android.util.AtomicFile
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

private const val VERSION = 1

/** A folder as it was at the last look. [changed] is its own time, which moves when a file comes or goes. */
data class Folder(
    val id: String,
    val changed: Long,
    val files: List<WhatsAppFile>,
    val folders: List<Pair<String, String>>,
)

/**
 * What the app already knows about WhatsApp's files, so it reads only what is new. It is kept on the phone. It holds
 * names and sizes, no content, and losing it costs only time.
 */
class Memory(
    private val file: File,
) {
    val folders = ConcurrentHashMap<String, Folder>()

    /** The fingerprints of files that were compared, and what is on the photos that were looked at. */
    val prints = ConcurrentHashMap<String, String>()

    /** True after one whole look. Until then the numbers are still growing. */
    @Volatile
    var isWhole = false // why: set once, when the first look is done

    val files get() = folders.values.flatMap { it.files }

    /** Nothing, or an old or broken file, means that it starts from zero. */
    fun load() {
        try {
            DataInputStream(AtomicFile(file).openRead().buffered()).use { input ->
                if (input.readInt() != VERSION) return
                val known = List(input.readInt()) { input.readFolder() }
                val seen = List(input.readInt()) { input.readUTF() to input.readUTF() }
                known.associateByTo(folders) { it.id }
                prints.putAll(seen)
                isWhole = true
            }
        } catch (_: IOException) {
            return
        } catch (_: IllegalArgumentException) {
            return // a count below zero: the file is broken
        }
    }

    /**
     * Only what is still there is kept. A full phone is no reason to stop: next time it reads again. Two
     * kinds of work save here, so one waits for the other.
     */
    @Synchronized
    fun save(shown: Collection<WhatsAppFile> = files) {
        val used = shown.flatMapTo(HashSet()) { listOf(it.startKey, it.wholeKey, it.lookKey) }
        prints.keys.retainAll(used)
        val target = AtomicFile(file)
        try {
            file.parentFile?.mkdirs()
            val out = target.startWrite()
            try {
                val data = DataOutputStream(out.buffered())
                data.writeInt(VERSION)
                val known = folders.values.toList()
                data.writeInt(known.size)
                known.forEach { data.write(it) }
                val seen = prints.entries.map { it.key to it.value }
                data.writeInt(seen.size)
                seen.forEach { (key, print) ->
                    data.writeUTF(key)
                    data.writeUTF(print)
                }
                data.flush()
                target.finishWrite(out)
            } catch (e: IOException) {
                target.failWrite(out)
                throw e
            }
        } catch (_: IOException) {
            return
        }
    }
}

/** A file that was changed gets a new key, so its old fingerprint is never used. */
internal val WhatsAppFile.startKey get() = "s $size $changed $id"
internal val WhatsAppFile.wholeKey get() = "w $size $changed $id"

/** The number goes up with a new model, so each photo is looked at again. Videos have their own rule and number. */
internal val WhatsAppFile.lookKey get() = "${if (isVideoToLookAt) "v3" else "l2"} $size $changed $id"

private fun DataOutputStream.write(folder: Folder) {
    writeUTF(folder.id)
    writeLong(folder.changed)
    writeInt(folder.files.size)
    folder.files.forEach {
        writeUTF(it.id)
        writeUTF(it.path)
        writeLong(it.size)
        writeLong(it.changed)
        writeUTF(it.mime)
        writeUTF(it.link)
    }
    writeInt(folder.folders.size)
    folder.folders.forEach { (id, name) ->
        writeUTF(id)
        writeUTF(name)
    }
}

private fun DataInputStream.readFolder(): Folder {
    val id = readUTF()
    val changed = readLong()
    val files =
        List(readInt()) {
            WhatsAppFile(
                id = readUTF(),
                parent = id,
                path = readUTF(),
                size = readLong(),
                changed = readLong(),
                mime = readUTF(),
                link = readUTF(),
            )
        }
    return Folder(id, changed, files, List(readInt()) { readUTF() to readUTF() })
}

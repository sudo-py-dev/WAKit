package com.wakit.app.sticker

import android.util.AtomicFile
import org.json.JSONException
import java.io.File
import java.io.IOException

/** The list of all packs. An old list stays whole until the new one is written. */
internal class PackFile(
    private val file: File,
) {
    private val safe = AtomicFile(file)

    fun read(): List<Pack> =
        try {
            packsFrom(safe.readFully().decodeToString())
        } catch (_: IOException) {
            emptyList()
        } catch (_: JSONException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }

    fun write(packs: List<Pack>) {
        file.parentFile?.mkdirs()
        val out = safe.startWrite()
        try {
            out.write(packs.toJson().toByteArray())
            safe.finishWrite(out)
        } catch (e: IOException) {
            safe.failWrite(out)
            throw e
        }
    }
}

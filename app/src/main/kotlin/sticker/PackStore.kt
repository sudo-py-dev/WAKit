package com.wakit.app.sticker

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.AtomicFile
import android.util.Size
import com.wakit.app.ui.readPhoto
import com.wakit.app.ui.within
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONException
import java.io.File
import java.io.IOException

private val SOURCE = Size(1024, 1024)

/** WhatsApp refuses a pack that mixes still and moving stickers. */
class MixedKinds : IOException("Mixed")

/**
 * The packs on the phone. The app writes them, and WhatsApp reads them at the same time, so one thing happens after
 * the other. First come the new files, then the list, and only then the old files go.
 */
class PackStore(
    private val folder: File,
    private val files: ContentResolver,
    private val cutOut: CutOut,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val list = AtomicFile(File(folder, "packs.json"))
    private val current by lazy { MutableStateFlow(read()) }

    /** The first look reads the phone's files. */
    val packs: StateFlow<List<Pack>> get() = current

    private fun read(): List<Pack> =
        try {
            packsFrom(list.readFully().decodeToString())
        } catch (_: IOException) {
            emptyList()
        } catch (_: JSONException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }

    fun find(id: String) = packs.value.find { it.id == id }

    /** Null for everything that is not in a pack, so no other file can be read. */
    @Synchronized
    fun file(
        packId: String,
        name: String,
    ): File? = File(folder, "$packId/$name").takeIf { name in find(packId)?.files.orEmpty() && it.isFile }

    /** The photo of a sticker, to crop it again. */
    fun photo(
        packId: String,
        sticker: Sticker,
    ): Bitmap = read(file(packId, sticker.source) ?: throw IOException("Gone"))

    /** The photo without its background. Null when nothing stands out in it. */
    fun cut(
        packId: String,
        sticker: Sticker,
    ): Bitmap? = file(packId, sticker.cut)?.let(::read) ?: cutOut.cut(photo(packId, sticker))

    private fun read(photo: File) = readPhoto(ImageDecoder.createSource(photo), toDraw = true) { it }

    /** The first photo starts the pack. When it is broken, no empty pack stays. */
    @Synchronized
    fun start(
        name: String,
        photo: Uri,
    ): Pack = add(Pack("pack-${now()}", name), photo)

    @Synchronized
    fun add(
        packId: String,
        photo: Uri,
    ): Pack = add(find(packId) ?: throw IOException("Gone"), photo)

    private fun add(
        pack: Pack,
        uri: Uri,
    ): Pack {
        if (pack.room == 0) throw IOException("Full")
        val photo = readPhoto(ImageDecoder.createSource(files, uri), toDraw = true) { it.within(SOURCE) }
        val sticker = Sticker(pack.nextSticker)
        return keep(
            pack.copy(nextSticker = pack.nextSticker + 1, stickers = pack.stickers + sticker),
            mapOf(sticker.source to photo.toSource(), sticker.file to stickerFile(photo, sticker.look)),
        )
    }

    /** A sticker that is ready, from a Telegram file: it goes in as it is, with no crop. */
    @Synchronized
    fun addReady(
        packId: String?,
        name: String,
        bytes: ByteArray,
        isMoving: Boolean,
    ): Pack {
        val pack = packId?.let { find(it) ?: throw IOException("Gone") } ?: Pack("pack-${now()}", name)
        if (pack.room == 0) throw IOException("Full")
        if (pack.stickers.isNotEmpty() && pack.isAnimated != isMoving) throw MixedKinds()
        val sticker = Sticker(pack.nextSticker)
        return keep(
            pack.copy(nextSticker = pack.nextSticker + 1, stickers = pack.stickers + sticker, isAnimated = isMoving),
            mapOf(sticker.source to bytes, sticker.file to bytes),
        )
    }

    /** [cut] is the photo without its background, when it is there already. */
    @Synchronized
    fun crop(
        packId: String,
        stickerId: Int,
        look: Look,
        cut: Bitmap? = null,
    ) {
        val pack = find(packId) ?: return
        // A crop makes a still file, and WhatsApp refuses a pack that mixes still and moving
        if (pack.isAnimated) throw IOException("A moving sticker cannot be changed")
        val old = pack.stickers.find { it.id == stickerId } ?: return
        if (old.look == look) return
        val new = old.copy(look = look, change = old.change + 1)
        keep(
            pack.copy(stickers = pack.stickers.map { if (it.id == stickerId) new else it }),
            if (look.isCutOut) {
                val shown = cut ?: cut(packId, old) ?: throw IOException("Nothing stands out")
                mapOf(new.file to stickerFile(shown, look), new.cut to shown.toSource())
            } else {
                mapOf(new.file to stickerFile(photo(packId, old), look))
            },
        )
    }

    @Synchronized
    fun rename(
        packId: String,
        name: String,
    ) {
        find(packId)?.let { keep(it.copy(name = name)) }
    }

    @Synchronized
    fun remove(
        packId: String,
        stickerId: Int,
    ) {
        find(packId)?.let { pack -> keep(pack.copy(stickers = pack.stickers.filter { it.id != stickerId })) }
    }

    @Synchronized
    fun delete(packId: String) {
        write(packs.value.filter { it.id != packId })
        File(folder, packId).deleteRecursively()
    }

    private fun keep(
        pack: Pack,
        new: Map<String, ByteArray> = emptyMap(),
    ): Pack {
        val home = File(folder, pack.id)
        home.mkdirs()
        new.forEach { (name, bytes) -> File(home, name).writeBytes(bytes) }
        val first = pack.stickers.firstOrNull()
        val tray = pack.tray?.let { File(home, it) }
        if (first != null && tray != null && !tray.isFile) {
            tray.writeBytes(trayFile(read(File(home, first.shown)), first.look))
        }
        val next = pack.copy(version = pack.version + 1)
        val isNew = find(pack.id) == null
        write(if (isNew) listOf(next) + packs.value else packs.value.map { if (it.id == pack.id) next else it })
        home
            .listFiles()
            .orEmpty()
            .filter { it.name !in next.files }
            .forEach { it.delete() }
        return next
    }

    private fun write(packs: List<Pack>) {
        folder.mkdirs()
        val out = list.startWrite()
        try {
            out.write(packs.toJson().toByteArray())
            list.finishWrite(out)
        } catch (e: IOException) {
            list.failWrite(out)
            throw e
        }
        current.value = packs
    }
}

package com.wakit.app.sticker

import android.graphics.Bitmap
import android.net.Uri
import androidx.core.net.toUri
import com.wakit.app.fit.samplePhoto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PackStoreTest {
    @get:Rule val temp = TemporaryFolder()

    private val files = RuntimeEnvironment.getApplication().contentResolver
    private val folder by lazy { File(temp.root, "stickers") }

    private fun store() = PackStore(folder, files, ::middleOf) { 5 }

    private fun photo(): Uri {
        val file = File(temp.root, "photo.png")
        file.outputStream().use { samplePhoto(300, 400).compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file.toUri()
    }

    private fun broken() = File(temp.root, "broken.jpg").apply { writeText("no photo") }.toUri()

    @Test
    fun `packs, crops and names are there after the app was closed`() {
        val store = store()
        val pack = store.start("א", photo())
        store.add(pack.id, photo())
        store.crop(pack.id, 2, Look(Shape.CIRCLE, 2f, 0.4f, 0.6f))
        store.rename(pack.id, "Family")
        val again = store().packs.value
        assertEquals(store.packs.value, again)
        assertEquals("Family", again.single().name)
        assertEquals(Look(Shape.CIRCLE, 2f, 0.4f, 0.6f), again.single().stickers[1].look)
    }

    @Test
    fun `WhatsApp sees each change, and no old file stays`() {
        val store = store()
        val first = store.start("a", photo())
        store.crop(first.id, 1, Look(Shape.SQUARE))
        val second = store.packs.value.single()
        assertTrue(second.version > first.version)
        assertNotEquals(first.stickers[0].file, second.stickers[0].file)
        assertNotEquals(first.tray, second.tray)
        val kept = File(folder, first.id).list().orEmpty().toSet()
        assertEquals(second.files.toSet(), kept)
    }

    @Test
    fun `a broken photo changes nothing`() {
        val store = store()
        assertThrows(IOException::class.java) { store.start("a", broken()) }
        assertEquals(emptyList<Pack>(), store.packs.value)
        val pack = store.start("a", photo())
        assertThrows(IOException::class.java) { store.add(pack.id, broken()) }
        assertEquals(
            1,
            store()
                .packs.value
                .single()
                .stickers.size,
        )
    }

    @Test
    fun `a sticker can be cropped again from the whole photo`() {
        val store = store()
        val pack = store.start("a", photo())
        store.crop(pack.id, 1, Look(Shape.SQUARE, 5f))
        val photo =
            store.photo(
                pack.id,
                store.packs.value
                    .single()
                    .stickers[0],
            )
        assertEquals(300 to 400, photo.width to photo.height)
    }

    @Test
    fun `without its background it stays, also after the app was closed, and the photo comes back`() {
        val store = store()
        val pack = store.start("a", photo())

        fun sticker(from: PackStore) =
            from.packs.value
                .single()
                .stickers
                .single()

        store.crop(pack.id, 1, Look(isCutOut = true))
        val again = store()
        assertTrue(sticker(again).look.isCutOut)
        assertEquals(150, again.cut(pack.id, sticker(again))?.width)
        assertEquals(300, again.photo(pack.id, sticker(again)).width)
        again.crop(pack.id, 1, Look())
        assertFalse(sticker(again).cut in File(folder, pack.id).list().orEmpty())
    }

    @Test
    fun `a pack of an older version opens`() {
        val pack = store().start("a", photo())
        val list = File(folder, "packs.json")
        val old = list.readText().replace(",\"cut\":false,\"turn\":0", "").replace(",\"animated\":false", "")
        assertFalse("cut" in old || "turn" in old || "animated" in old)
        list.writeText(old)
        assertEquals(listOf(pack), store().packs.value)
    }

    @Test
    fun `no other file can be read, and deleting takes all files away`() {
        val store = store()
        val pack = store.start("a", photo())
        assertNotNull(store.file(pack.id, pack.stickers[0].file))
        listOf("../packs.json", "packs.json", "", "2-0.webp").forEach { assertNull(it, store.file(pack.id, it)) }
        store.delete(pack.id)
        assertFalse(File(folder, pack.id).exists())
        assertNull(store.file(pack.id, pack.stickers[0].file))
    }

    @Test
    fun `a pack never holds more than 30`() {
        val pack = Pack("a", "a", stickers = List(MOST_STICKERS) { Sticker(it) })
        folder.mkdirs()
        File(folder, "packs.json").writeText(listOf(pack).toJson())
        assertThrows(IOException::class.java) { store().add("a", photo()) }
    }
}

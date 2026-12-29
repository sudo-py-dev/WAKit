package com.wakit.app.sticker

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * WhatsApp's own rules, from StickerPackValidator in WhatsApp/stickers, run on the packs this app makes.
 * A pack that breaks one of them is refused whole, with "There's a problem with the sticker pack".
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WhatsAppRulesTest {
    @get:Rule val temp = TemporaryFolder()

    private val files = RuntimeEnvironment.getApplication().contentResolver
    private val folder by lazy { File(temp.root, "stickers") }
    private val store by lazy { PackStore(folder, files, { null }) { 5 } }

    @Test
    fun `a pack of still stickers keeps the rules`() {
        val pack = store.addReady(null, "Still", stillSticker(), isMoving = false)
        repeat(2) { store.addReady(pack.id, "Still", stillSticker(), isMoving = false) }
        val full = checkNotNull(store.find(pack.id))
        assertEquals(3, full.stickers.size)
        full.stickers.forEach { sticker ->
            val bytes = checkNotNull(store.file(full.id, sticker.file)).readBytes()
            assertTrue("static ${bytes.size}", bytes.size <= 100 * 1024)
            assertEquals(512, bounds(bytes).first)
            assertEquals(512, bounds(bytes).second)
            assertEquals("a still sticker is one frame", 0, frames(bytes).size)
        }
        tray(full)
    }

    @Test
    fun `a pack of moving stickers keeps the rules`() {
        val pack = store.addReady(null, "Moving", movingSticker(20), isMoving = true)
        repeat(2) { store.addReady(pack.id, "Moving", movingSticker(20), isMoving = true) }
        val full = checkNotNull(store.find(pack.id))
        full.stickers.forEach { sticker ->
            val bytes = checkNotNull(store.file(full.id, sticker.file)).readBytes()
            assertTrue("animated ${bytes.size}", bytes.size <= 500 * 1024)
            assertEquals(512, bounds(bytes).first)
            val lengths = frames(bytes)
            assertTrue("more than one frame", lengths.size > 1)
            assertTrue("frames of at least 8 ms: $lengths", lengths.all { it >= 8 })
            assertTrue("at most 10 s: ${lengths.sum()}", lengths.sum() <= 10_000)
        }
        tray(full)
    }

    @Test
    fun `a long recording still fits in ten seconds`() {
        val bytes = shrinkToWhatsApp(List(160) { page() })
        val lengths = frames(bytes)
        assertTrue("more than one frame", lengths.size > 1)
        assertTrue("at most 10 s: ${lengths.sum()}", lengths.sum() <= 10_000)
    }

    private fun tray(pack: Pack) {
        val name = checkNotNull(pack.tray)
        val bytes = checkNotNull(store.file(pack.id, name)).readBytes()
        assertTrue("tray ${bytes.size}", bytes.size <= 50 * 1024)
        val picture = checkNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
        assertTrue("tray is 24 to 512", picture.width in 24..512 && picture.height in 24..512)
    }

    private fun bounds(bytes: ByteArray): Pair<Int, Int> {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        return options.outWidth to options.outHeight
    }

    /** The length of each frame in an animated WebP, read the way WhatsApp's reader does. */
    private fun frames(webp: ByteArray): List<Int> {
        val out = mutableListOf<Int>()
        var at = 12
        while (at + 8 <= webp.size) {
            val name = webp.decodeToString(at, at + 4)
            val length = read32(webp, at + 4)
            if (name == "ANMF") {
                out += read24(webp, at + 8 + 12)
            }
            at += 8 + length + length % 2
        }
        return out
    }

    private fun read24(
        bytes: ByteArray,
        at: Int,
    ): Int {
        val low = bytes[at].toInt() and 0xFF
        val middle = bytes[at + 1].toInt() and 0xFF
        val high = bytes[at + 2].toInt() and 0xFF
        return low or (middle shl 8) or (high shl 16)
    }

    private fun read32(
        bytes: ByteArray,
        at: Int,
    ): Int {
        val low = read24(bytes, at)
        return low or ((bytes[at + 3].toInt() and 0xFF) shl 24)
    }

    private fun page(): Bitmap = createBitmap(512, 512).also { it.eraseColor(0x80224466.toInt()) }

    private fun stillSticker(): ByteArray {
        val out = ByteArrayOutputStream()
        page().scale(512, 512).compress(Bitmap.CompressFormat.WEBP_LOSSY, 90, out)
        return out.toByteArray()
    }

    private fun movingSticker(count: Int): ByteArray = shrinkToWhatsApp(List(count) { page() })
}

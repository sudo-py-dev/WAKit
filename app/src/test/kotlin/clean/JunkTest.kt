package com.wakit.app.clean

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import androidx.test.core.app.ApplicationProvider
import com.wakit.app.WakitApp
import com.wakit.app.fit.samplePhoto
import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp
import com.wakit.app.work.Steps
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Stands in for the model: it finds what the width of the photo says, and 9 is a photo to keep. */
class WidthEye : Eye {
    override fun look(photo: Bitmap) = Junk.entries.getOrNull(photo.width - 1)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class JunkTest {
    private val day = 86_400_000L
    private val now = 1_700_000_000_000

    private fun file(
        name: String,
        days: Int,
        folder: String = "WhatsApp Images",
    ) = WhatsAppFile(name, folder, "$folder/$name", 100, now - days * day, "image/jpeg", name)

    private val files = listOf(file("1", 200), file("9", 300), file("broken", 400), file("2", 100))

    @Test
    fun `each photo is looked at once, the oldest first, and one that does not open is tried again`() =
        runTest {
            val read = mutableListOf<String>()
            val finder =
                JunkFinder(StandardTestDispatcher(testScheduler), { file ->
                    read += file.name
                    file.name.toIntOrNull()?.let { createBitmap(it, 1) }
                }) { WidthEye() }
            val memory = Memory(File(""))
            val steps = mutableListOf<Steps>()
            finder.look(files, memory, steps::add)
            assertEquals(listOf("broken", "9", "1", "2"), read)
            assertEquals(mapOf("1" to Junk.CARDS, "2" to Junk.SCREENSHOTS), finder.known(files, memory))
            assertEquals(Steps(4, 4), steps.last())
            read.clear()
            finder.look(files, memory, steps::add)
            assertEquals(listOf("broken"), read)
            finder.forget(files, memory)
            assertEquals("Scan again starts from nothing", emptyMap<String, Junk>(), finder.known(files, memory))
            read.clear()
            finder.look(files, memory, steps::add)
            assertEquals(4, read.size)
        }

    @Test
    fun `only old files are junk, and old stickers need no look`() {
        val stickers = listOf(file("new.webp", 10, "WhatsApp Stickers"), file("old.webp", 200, "WhatsApp Stickers"))
        val noTime = file("3", 0).copy(changed = 0)
        val state =
            CleanState(
                WhatsApp.REGULAR,
                Stage.READY,
                files + stickers + noTime,
                junk = mapOf("1" to Junk.CARDS, "2" to Junk.CARDS, "3" to Junk.CARDS),
                before = monthsBefore(now, 6),
            )
        assertEquals(listOf("1"), state.on(Shelf.OLD_CARDS).map { it.name })
        assertEquals(listOf("old.webp"), state.on(Shelf.OLD_STICKERS).map { it.name })
        assertEquals(2, state.copy(before = monthsBefore(now, 3)).on(Shelf.OLD_CARDS).size)
        assertEquals("Not known yet, so nothing is junk", 0, state.copy(before = 0).on(Shelf.OLD_STICKERS).size)
    }

    @Test
    fun `the taught numbers say card, screenshot, and a photo to keep`() {
        val app = ApplicationProvider.getApplicationContext<WakitApp>()
        val bytes = checkNotNull(javaClass.getResourceAsStream("/like.bin")).use { it.readBytes() }
        val like = FloatArray(bytes.size / 4)
        ByteBuffer
            .wrap(bytes)
            .order(ByteOrder.LITTLE_ENDIAN)
            .asFloatBuffer()
            .get(like)
        val sums = Sums(app.assets.numbers("junk.bin"))
        val found = like.toList().chunked(1024).map { sums.junkOf(it.toFloatArray()) }
        assertEquals(listOf(Junk.CARDS, Junk.SCREENSHOTS, null), found)
    }

    @Test
    fun `a blurry photo is less sharp than the same photo`() {
        val photo = samplePhoto(LOOK_PX, LOOK_PX)
        Canvas(photo).drawText("WAKit", 20f, 120f, Paint().apply { textSize = 40f })
        val blurry = photo.scale(9, 9).scale(LOOK_PX, LOOK_PX)
        assertTrue("${sharpness(photo.dots())}", sharpness(photo.dots()) > 20)
        assertTrue("${sharpness(blurry.dots())}", sharpness(blurry.dots()) < 8)
    }
}

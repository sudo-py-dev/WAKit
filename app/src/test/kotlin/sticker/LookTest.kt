package com.wakit.app.sticker

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.Size
import androidx.core.graphics.createBitmap
import com.wakit.app.fit.samplePhoto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LookTest {
    private val photo = Size(400, 300)

    private fun drawn(look: Look): Bitmap =
        createBitmap(
            STICKER_PX,
            STICKER_PX,
        ).also { android.graphics.Canvas(it).drawSticker(samplePhoto(400, 300), look) }

    @Test
    fun `the crop never leaves the photo`() {
        val random = Random(1)
        var look = Look(Shape.CIRCLE) // why: the next move starts from the last one
        repeat(500) {
            fun any() = random.nextFloat() * 4 - 2
            look = look.moved(any(), any(), random.nextFloat() * 2, photo)
            val window = look.windowOn(photo)
            assertTrue("$window", window.left >= -0.01f && window.top >= -0.01f)
            assertTrue("$window", window.right <= 400.01f && window.bottom <= 300.01f)
            assertEquals(window.width(), window.height(), 0.01f)
        }
    }

    @Test
    fun `the photo goes with the finger, and comes back from the edge at once`() {
        val start = Look(Shape.SQUARE, zoom = 2f)
        val moved = start.moved(0.1f, 0f, 1f, photo)
        assertEquals(15f, start.windowOn(photo).left - moved.windowOn(photo).left, 0.01f)
        val far = start.moved(50f, 0f, 1f, photo)
        assertEquals(0f, far.windowOn(photo).left, 0.01f)
        assertEquals(15f, far.moved(-0.1f, 0f, 1f, photo).windowOn(photo).left, 0.01f)
    }

    @Test
    fun `around the shape it is see-through`() {
        Shape.entries.forEach { shape ->
            val sticker = drawn(Look(shape))
            assertEquals("$shape", 0, Color.alpha(sticker.getPixel(2, 2)))
            assertEquals("$shape", 255, Color.alpha(sticker.getPixel(256, 256)))
        }
        assertEquals("the corner of a circle", 0, Color.alpha(drawn(Look(Shape.CIRCLE)).getPixel(60, 60)))
        assertEquals("the corner of a square", 255, Color.alpha(drawn(Look(Shape.SQUARE)).getPixel(60, 60)))
    }

    @Test
    fun `each file keeps to WhatsApp's rules, also the hardest photo`() {
        val random = Random(2)
        val noise = createBitmap(1024, 1024)
        noise.setPixels(IntArray(1024 * 1024) { random.nextInt() or (255 shl 24) }, 0, 1024, 0, 0, 1024, 1024)
        listOf(noise, samplePhoto(1, 1), samplePhoto(3, 1024)).forEach { photo ->
            Shape.entries.forEach { shape ->
                val sticker = stickerFile(photo, Look(shape))
                val tray = trayFile(photo, Look(shape))
                assertTrue("${sticker.size}", sticker.size < MOST_STICKER_BYTES)
                assertTrue("${tray.size}", tray.size < MOST_TRAY_BYTES)
                val read = BitmapFactory.decodeByteArray(sticker, 0, sticker.size)
                assertEquals(STICKER_PX to STICKER_PX, read.width to read.height)
                assertEquals("RIFF", sticker.decodeToString(0, 4))
            }
        }
    }

    @Test
    fun `four quarters are one whole turn, and the slider stops on a quarter`() {
        val turns = generateSequence(Look()) { it.turnedBy(QUARTER) }.take(5).map { it.turn }.toList()
        assertEquals(listOf(0f, 90f, 180f, -90f, 0f), turns)
        assertEquals(listOf(90f, -90f, 0f, 80f), listOf(87f, -93f, 3f, 80f).map(::snapped))
    }

    @Test
    fun `a turned sticker is never cut at its edge`() {
        Shape.entries.forEach { shape ->
            listOf(15f, 45f, 90f, -120f, 180f).forEach { turn ->
                val sticker = drawn(Look(shape, turn = turn))
                val edge = (0 until STICKER_PX).flatMap { listOf(it to 3, it to 508, 3 to it, 508 to it) }
                assertTrue("$shape $turn", edge.all { (x, y) -> Color.alpha(sticker.getPixel(x, y)) == 0 })
                assertEquals("$shape $turn", 255, Color.alpha(sticker.getPixel(256, 256)))
            }
        }
    }

    @Test
    fun `a turned photo still goes with the finger`() {
        val photo = Size(1000, 1000)
        val upsideDown = Look(Shape.SQUARE, zoom = 2f, turn = 180f).moved(0.1f, 0f, 1f, photo)
        assertEquals(0.55f, upsideDown.middleX, 0.001f)
        val onItsSide = Look(Shape.CIRCLE, zoom = 2f, turn = 90f).moved(0.1f, 0f, 1f, photo)
        assertEquals(0.5f, onItsSide.middleX, 0.001f)
        assertEquals(0.55f, onItsSide.middleY, 0.001f)
    }
}

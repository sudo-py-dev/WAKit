package com.wakit.app.sticker

import android.graphics.Bitmap
import android.graphics.Color
import com.wakit.app.fit.samplePhoto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** Stands in for the model: only the middle of the photo stands out. */
fun middleOf(photo: Bitmap): Bitmap? =
    Bitmap.createBitmap(photo, photo.width / 4, photo.height / 4, photo.width / 2, photo.height / 2)

/** A circle that stands out, in the middle of the photo. */
fun sampleSure() =
    FloatArray(MODEL_PX * MODEL_PX) {
        val x = it % MODEL_PX - MODEL_PX / 2
        val y = it / MODEL_PX - MODEL_PX / 2
        if (x * x + y * y < 80 * 80) 1f else 0f
    }

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CutOutTest {
    private val photo = samplePhoto(640, 960)

    @Test
    fun `only what stands out stays, with nothing empty around it`() {
        val cut = checkNotNull(photo.keepOnly(sampleSure()))
        assertEquals("half of the photo's width", 320f, cut.width.toFloat(), 8f)
        assertEquals("half of its height", 480f, cut.height.toFloat(), 12f)
        assertEquals("the corner is empty", 0, Color.alpha(cut.getPixel(2, 2)))
        assertEquals("the middle is the photo's", photo.getPixel(320, 480), cut.getPixel(cut.width / 2, cut.height / 2))
    }

    @Test
    fun `nothing that stands out is no sticker`() {
        assertNull(photo.keepOnly(FloatArray(MODEL_PX * MODEL_PX)))
        assertNull(photo.keepOnly(FloatArray(MODEL_PX * MODEL_PX) { 0.1f }))
    }

    @Test
    fun `all of the photo and a tiny photo work too`() {
        val all = FloatArray(MODEL_PX * MODEL_PX) { 1f }
        assertEquals(640, photo.keepOnly(all)?.width)
        assertTrue(checkNotNull(samplePhoto(1, 1).keepOnly(all)).width == 1)
    }

    @Test
    fun `the model is asked with the numbers it was taught`() {
        val blue = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(0, 51, 255)) }
        val question = questionFor(blue).asFloatBuffer()
        assertEquals(MODEL_PX * MODEL_PX * 3, question.remaining())
        assertEquals((0f - 0.485f) / 0.229f, question.get(0), 0.001f)
        assertEquals((0.2f - 0.456f) / 0.224f, question.get(1), 0.001f)
        assertEquals((1f - 0.406f) / 0.225f, question.get(2), 0.001f)
    }
}

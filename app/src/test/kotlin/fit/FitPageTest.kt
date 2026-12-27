package com.wakit.app.fit

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Size
import com.wakit.app.ui.within
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FitPageTest {
    private fun plain(
        width: Int,
        height: Int,
        color: Int,
    ) = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }

    @Test
    fun `every page is a full status with nothing cut`() {
        listOf(400 to 300, 300 to 400, 1080 to 1920, 5 to 4000, 4000 to 5, 1 to 1).forEach { (wide, high) ->
            val place = placeOf(wide, high)
            assertTrue("$wide x $high", place.left >= -0.01f && place.top >= -0.01f)
            assertEquals(
                "$wide x $high",
                wide / high.toFloat(),
                place.width() / place.height(),
                wide / high * 0.01f + 0.01f,
            )
            Back.entries.forEach { back ->
                val page = drawPage(plain(wide, high, Color.RED), back)
                assertEquals(PAGE, Size(page.width, page.height))
                assertEquals(255, Color.alpha(page.getPixel(0, 0)))
            }
        }
    }

    @Test
    fun `the background is what was chosen`() {
        val photo = plain(400, 300, Color.rgb(200, 40, 60))

        fun edge(back: Back) = drawPage(photo, back).getPixel(5, 5)
        assertEquals(Color.WHITE, edge(Back.WHITE))
        assertEquals(Color.BLACK, edge(Back.BLACK))
        listOf(Back.OWN_COLOR, Back.BLUR).forEach { assertEquals(200f, Color.red(edge(it)).toFloat(), 4f) }
    }

    @Test
    fun `a huge photo is read small, and a small one keeps its size`() {
        assertEquals(Size(1080, 810), Size(8000, 6000).within(PAGE))
        assertEquals(Size(300, 200), Size(300, 200).within(PAGE))
        assertEquals(Size(1, 1920), Size(3, 60_000).within(PAGE))
    }

    @Test
    fun `a page is quick`() {
        val photo = samplePhoto(1080, 1440)
        drawPage(photo, Back.BLUR)
        val start = System.nanoTime()
        repeat(5) { drawPage(photo, Back.BLUR) }
        val ms = (System.nanoTime() - start) / 5_000_000
        println("A blurred page: $ms ms")
        assertTrue("$ms ms", ms < 400)
    }
}

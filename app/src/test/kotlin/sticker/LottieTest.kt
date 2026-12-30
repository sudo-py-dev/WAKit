package com.wakit.app.sticker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

/** A .tgs is a Lottie drawing in a gzip: it is opened, drawn picture by picture, and packed for WhatsApp. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LottieTest {
    @Test
    fun `the gzip of a drawing is opened`() {
        val packed = ByteArrayOutputStream()
        GZIPOutputStream(packed).use { it.write(DRAWING.toByteArray()) }
        assertEquals(DRAWING, tgsJson(ByteArrayInputStream(packed.toByteArray())))
    }

    @Test
    fun `a small file that unpacks to a huge one is refused, and does not fill the phone`() {
        val packed = ByteArrayOutputStream()
        val empty = ByteArray(1_000_000)
        GZIPOutputStream(packed).use { zip -> repeat(20) { zip.write(empty) } }
        assertTrue("packed: ${packed.size()}", packed.size() < 100_000)
        val refused = assertThrows(NotTaken::class.java) { tgsJson(ByteArrayInputStream(packed.toByteArray())) }
        assertEquals(Why.TOO_BIG, refused.why)
    }

    @Test
    fun `the drawing becomes see-through pictures`() {
        val pictures = drawingPictures(DRAWING)
        assertTrue("pictures: ${pictures.size}", pictures.size in 10..16)
        assertEquals(STICKER_PX, pictures.first().width)
        assertEquals(STICKER_PX, pictures.first().height)
        assertTrue("the middle is drawn", pictures.first().getPixel(STICKER_PX / 2, STICKER_PX / 2) ushr 24 > 0)
        assertEquals("the corner stays empty", 0, pictures.first().getPixel(2, 2))
    }

    @Test
    fun `the drawing becomes one moving webp that WhatsApp takes`() {
        val made = shrinkToWhatsApp(drawingPictures(DRAWING))
        assertEquals("RIFF", made.decodeToString(0, 4))
        assertEquals("WEBP", made.decodeToString(8, 12))
        assertTrue(made.decodeToString().contains("ANIM"))
        assertTrue("size: ${made.size}", made.size <= MOST_ANIMATED_BYTES)
    }

    companion object {
        /** One blue square in the middle, one second long, the way Telegram packs a drawing. */
        private const val DRAWING =
            """{"v":"5.5.7","fr":15,"ip":0,"op":15,"w":512,"h":512,"nm":"tgs","ddd":0,"assets":[],"layers":[""" +
                """{"ddd":0,"ind":1,"ty":4,"nm":"square","sr":1,""" +
                """"ks":{"o":{"a":0,"k":100},"r":{"a":0,"k":0},"p":{"a":0,"k":[256,256,0]},""" +
                """"a":{"a":0,"k":[0,0,0]},"s":{"a":0,"k":[100,100,100]}},"ao":0,""" +
                """"shapes":[{"ty":"rc","d":1,"s":{"a":0,"k":[200,200]},"p":{"a":0,"k":[0,0]},"r":{"a":0,"k":0}},""" +
                """{"ty":"fl","c":{"a":0,"k":[0.23,0.51,0.96,1]},"o":{"a":0,"k":100},"r":1}],""" +
                """"ip":0,"op":15,"st":0,"bm":0}]}"""
    }
}

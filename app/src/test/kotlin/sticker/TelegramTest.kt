package com.wakit.app.sticker

import com.wakit.app.TELEGRAM_KINDS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class TelegramTest {
    @Test
    fun `each kind of telegram sticker is known`() {
        assertEquals(TelegramKind.STILL, telegramKind("a.webp", "image/webp"))
        assertEquals(TelegramKind.STILL, telegramKind("a.png", null))
        assertEquals(TelegramKind.MOVING, telegramKind("a.webm", "video/webm"))
        assertEquals(TelegramKind.MOVING, telegramKind("a.gif", "image/gif"))
        assertEquals(TelegramKind.LOTTIE, telegramKind("a.tgs", "application/x-tgsticker"))
        assertEquals(TelegramKind.OTHER, telegramKind("a.txt", "text/plain"))
    }

    @Test
    fun `a downloaded sticker is known by what is inside it`() {
        // A downloader hands a .tgs over as octet-stream, and sometimes with no name at all
        assertEquals(TelegramKind.LOTTIE, telegramKind("sticker.tgs", "application/octet-stream"))
        assertEquals(TelegramKind.LOTTIE, sniffKind(byteArrayOf(0x1F, 0x8B.toByte(), 8, 0)))
        assertEquals(TelegramKind.ARCHIVE, sniffKind(byteArrayOf('P'.code.toByte(), 'K'.code.toByte(), 3, 4)))
        assertEquals(null, sniffKind(byteArrayOf(0xFF.toByte(), 0xD8.toByte())))
        // The picker offers what a downloader produces, or the file cannot be chosen at all
        for (mime in listOf("application/octet-stream", "application/gzip", "application/zip")) {
            assertTrue(mime, mime in TELEGRAM_KINDS)
        }
        assertTrue("image/webp" in TELEGRAM_KINDS)
        assertTrue("application/x-tgsticker" in TELEGRAM_KINDS)
    }

    @Test
    fun `moving pictures become one animated webp`() {
        val frame = packedPicture()
        val made = animatedWebp(listOf(WebpFrame(frame, 67), WebpFrame(frame, 67)), STICKER_PX)
        assertEquals("RIFF", made.decodeToString(0, 4))
        assertEquals("WEBP", made.decodeToString(8, 12))
        val text = made.decodeToString()
        assertTrue(text.contains("VP8X"))
        assertTrue(text.contains("ANIM"))
        assertEquals(2, text.split("ANMF").size - 1)
        // The size in the head is all the rest of the file
        val size =
            (made[4].toInt() and 0xFF) or ((made[5].toInt() and 0xFF) shl 8) or
                ((made[6].toInt() and 0xFF) shl 16) or ((made[7].toInt() and 0xFF) shl 24)
        assertEquals(made.size - 8, size)
    }

    /** A small packed picture, as Android would make it: a head and one VP8 part. */
    private fun packedPicture(): ByteArray {
        val body = ByteArrayOutputStream()
        body.write("WEBP".toByteArray())
        body.write("VP8 ".toByteArray())
        body.write(byteArrayOf(4, 0, 0, 0, 1, 2, 3, 4))
        val out = ByteArrayOutputStream()
        out.write("RIFF".toByteArray())
        out.write(byteArrayOf(body.size().toByte(), 0, 0, 0))
        out.write(body.toByteArray())
        return out.toByteArray()
    }
}

package com.wakit.app.clean

import android.graphics.Bitmap
import androidx.core.graphics.createBitmap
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VideoJunkTest {
    private val day = 86_400_000L
    private val now = 1_700_000_000_000

    private fun video(
        name: String,
        days: Int,
    ) = WhatsAppFile(name, "WhatsApp Video", "WhatsApp Video/$name.mp4", 100, now - days * day, "video/mp4", name)

    private val card = listOf(1f, 0f, 0f)
    private val keep = listOf(0f, 0f, 1f)
    private val twoKinds = listOf(card, card) + List(3) { listOf(0f, 1f, 0f) }

    @Test
    fun `the pictures of a video say together what it is`() {
        assertEquals(Junk.CARDS, videoJunk(listOf(card, card, card, card, keep)))
        assertEquals("Ordinary, with words at the end", null, videoJunk(listOf(keep, keep, keep, card, card)))
        val unsure = listOf(0.5f, 0.2f, 0.3f)
        assertEquals("Each a little unsure, but all of them", Junk.CARDS, videoJunk(List(5) { unsure }))
        assertEquals("Two kinds are junk too, and the bigger one names it", Junk.SCREENSHOTS, videoJunk(twoKinds))
        assertEquals("One picture is never enough", null, videoJunk(listOf(card)))
        assertEquals("No picture at all", null, videoJunk(emptyList()))
    }

    @Test
    fun `a greeting that starts and ends in black is found, and black alone is nothing`() {
        assertEquals(Junk.CARDS, videoJunk(listOf(null, card, card, card, null)))
        assertEquals(null, videoJunk(listOf(null, null, card, null, null)))
        assertEquals(null, videoJunk(List(5) { null }))
    }

    @Test
    fun `videos are looked at again with the new rule, and photos are not`() {
        assertTrue(video("a", 1).lookKey.startsWith("v3"))
        assertTrue(video("a", 1).copy(path = "WhatsApp Images/a.jpg", mime = "image/jpeg").lookKey.startsWith("l2"))
    }

    @Test
    fun `a video is looked at through its pictures, and one that cannot be read is tried again`() =
        runTest {
            val cards = video("cards", 10)
            val mixed = video("mixed", 20)
            val alone = video("alone", 30)
            val broken = video("broken", 40)
            val videos = listOf(cards, mixed, alone, broken)
            val pictures: (WhatsAppFile) -> List<Bitmap> =
                { file ->
                    when (file.name.removeSuffix(".mp4")) {
                        "cards" -> List(3) { createBitmap(1, 1) }
                        "mixed" -> listOf(createBitmap(1, 1), createBitmap(9, 1), createBitmap(9, 1))
                        "alone" -> listOf(createBitmap(1, 1))
                        else -> emptyList()
                    }
                }
            val finder = JunkFinder(StandardTestDispatcher(testScheduler), { null }, pictures) { WidthEye() }
            val memory = Memory(File(""))
            val steps = mutableListOf<Steps>()
            finder.look(videos, memory, steps::add, lookVideos = true)
            assertEquals(mapOf("cards" to Junk.CARDS), finder.known(videos, memory))
            assertEquals(Steps(4, 4), steps.last())
            finder.look(videos, memory, steps::add, lookVideos = true)
            assertEquals(
                "The broken one is tried again, the rest is known",
                mapOf("cards" to Junk.CARDS),
                finder.known(videos, memory),
            )
        }

    @Test
    fun `videos are left alone unless the person asked for them`() =
        runTest {
            val cards = video("cards", 10)
            val finder =
                JunkFinder(StandardTestDispatcher(testScheduler), { null }, { List(3) { createBitmap(1, 1) } }) {
                    WidthEye()
                }
            val memory = Memory(File(""))
            finder.look(listOf(cards), memory, {})
            assertEquals(emptyMap<String, Junk>(), finder.known(listOf(cards), memory))
        }
}

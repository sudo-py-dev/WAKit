package com.wakit.app.clean

import android.graphics.Bitmap
import androidx.core.graphics.createBitmap
import com.wakit.app.work.Steps
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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

    @Test
    fun `two of three pictures have to agree, and blur is no vote`() {
        assertEquals(Junk.CARDS, videoJunk(listOf(Junk.CARDS, Junk.CARDS, null)))
        assertEquals(Junk.SCREENSHOTS, videoJunk(listOf(Junk.BLURRY, Junk.SCREENSHOTS, Junk.SCREENSHOTS)))
        assertEquals("One picture is never enough", null, videoJunk(listOf(Junk.CARDS)))
        assertEquals("No picture at all is never enough", null, videoJunk(emptyList()))
        assertEquals("A different one each time", null, videoJunk(listOf(Junk.CARDS, Junk.SCREENSHOTS, null)))
        assertEquals("Blur alone is not junk", null, videoJunk(listOf(Junk.BLURRY, Junk.BLURRY, Junk.BLURRY)))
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
                        "mixed" -> listOf(createBitmap(1, 1), createBitmap(2, 1), createBitmap(9, 1))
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

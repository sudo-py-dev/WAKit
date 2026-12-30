package com.wakit.app.clean

import android.graphics.Bitmap
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/** The model holds one set of buffers, so two questions at once fill them twice and the app falls. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class JunkOneAtATimeTest {
    private val now = 1_700_000_000_000L

    private fun photo(i: Int) =
        WhatsAppFile("p$i", "WhatsApp Images", "WhatsApp Images/$i.jpg", 100, now - i * 1_000L, "image/jpeg", "p$i")

    @Test
    fun `the model is asked one picture at a time, and the pictures are still read side by side`() =
        runBlocking {
            val pool = Executors.newFixedThreadPool(4).asCoroutineDispatcher()
            try {
                val inside = AtomicInteger()
                val most = AtomicInteger()
                val reads = AtomicInteger()
                val eye =
                    object : Eye {
                        override fun look(photo: Bitmap): Junk? {
                            most.updateAndGet { maxOf(it, inside.incrementAndGet()) }
                            Thread.sleep(2)
                            inside.decrementAndGet()
                            return null
                        }

                        override fun shares(picture: Bitmap): List<Float>? = null
                    }
                val finder =
                    JunkFinder(
                        pool,
                        { file ->
                            reads.incrementAndGet()
                            createBitmap(LOOK_PX, LOOK_PX).takeIf { file.name.isNotEmpty() }
                        },
                    ) { eye }
                finder.look(List(8) { photo(it) }, Memory(File("")), {})
                assertEquals("One question at a time", 1, most.get())
                assertEquals("Every picture was read", 8, reads.get())
            } finally {
                pool.close()
            }
        }
}

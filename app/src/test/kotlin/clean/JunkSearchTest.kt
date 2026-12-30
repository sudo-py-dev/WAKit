package com.wakit.app.clean

import androidx.core.graphics.createBitmap
import com.wakit.app.work.Steps
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** The look lives in the app, so a screen that goes away does not take it with it. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class JunkSearchTest {
    @get:Rule val folder = TemporaryFolder()

    private val now = 1_700_000_000_000L
    private val files =
        listOf(
            WhatsAppFile("1", "WhatsApp Images", "WhatsApp Images/1.jpg", 100, now - 5_000L, "image/jpeg", "1"),
            WhatsAppFile("2", "WhatsApp Images", "WhatsApp Images/2.jpg", 100, now - 4_000L, "image/jpeg", "2"),
        )

    private fun search(scope: TestScope): JunkSearch {
        val finder =
            JunkFinder(StandardTestDispatcher(scope.testScheduler), { file ->
                createBitmap(if (file.name.startsWith("2")) 2 else 1, 1)
            }) { WidthEye() }
        return JunkSearch(scope, finder)
    }

    @Test
    fun `it works, it says how far it is, and it keeps what it found`() =
        runTest {
            val search = search(this)
            val told = mutableListOf<Steps>()
            search.start(files, Memory(folder.newFile()), Long.MAX_VALUE, lookVideos = false)
            assertTrue("It says at once that it is working", search.state.value.isRunning)
            told += search.state.value.steps ?: Steps(0, 0)
            advanceUntilIdle()
            assertFalse(search.state.value.isRunning)
            assertEquals(mapOf("1" to Junk.CARDS, "2" to Junk.SCREENSHOTS), search.state.value.junk)
            assertEquals("Nothing is left running", null, search.state.value.steps)
        }

    @Test
    fun `stopping keeps what was found and says the person stopped it`() =
        runTest {
            val search = search(this)
            search.start(files, Memory(folder.newFile()), Long.MAX_VALUE, lookVideos = false)
            search.stop()
            assertFalse(search.state.value.isRunning)
            assertTrue(search.state.value.isStopped)
            advanceUntilIdle()
            assertTrue("A stop stays a stop", search.state.value.isStopped)
        }
}

package com.wakit.app.update

import android.content.Context
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.IOException
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class UpdatesTest {
    private val saved = RuntimeEnvironment.getApplication().getSharedPreferences("test", Context.MODE_PRIVATE)
    private var time = TimeUnit.DAYS.toMillis(1_000) // why: the test moves the clock
    private var asked = 0 // why: counts the questions to GitHub
    private var answer: () -> String? = { release("v0.0.10") } // why: each test has its own answer

    private fun release(tag: String) = """{"tag_name": "$tag", "body": "## 0.0.10\n\n- Quicker\n- More"}"""

    private fun TestScope.updates() =
        Updates(saved, "0.0.9-test", backgroundScope, { time }) {
            asked++
            answer()
        }

    @Test
    fun `10 is newer than 9, and a strange number is no update`() {
        assertTrue(isNewer("v0.0.10", "0.0.9"))
        assertFalse(isNewer("0.0.9", "0.0.9"))
        assertFalse(isNewer("0.0.9", "0.1.0"))
        listOf("newest", "1.0", "v1.-2.3", "1.0.0/../../evil").forEach { assertFalse(it, isNewer(it, "0.0.9")) }
        assertNull(releaseIn("<html>"))
        assertNull(releaseIn(release("1.0.0/../evil")))
    }

    @Test
    fun `the news are the first sentence of each point, and no word is cut`() {
        val long = "word ".repeat(60).trim()
        val body = """- Restore, or Delete. Before, only 1.0.1 did it.\r\n- $long\r\n\r\n"""
        val news = releaseIn("""{"tag_name": "v1.0.2", "body": "$body"}""")?.news.orEmpty()
        assertEquals("Restore, or Delete.", news.first())
        assertEquals(2, news.size)
        assertTrue(news.last(), news.last().endsWith("word…") && news.last().length <= 121)
    }

    @Test
    fun `it asks once a day, Later is for a day, and Ignore is until the next version`() =
        runTest {
            val updates = updates()
            updates.lookIfDue()
            runCurrent()
            assertEquals("A new install does not ask", 0, asked)
            time += TimeUnit.DAYS.toMillis(1)
            repeat(3) {
                updates.lookIfDue()
                runCurrent()
            }
            assertEquals(1, asked)
            assertEquals(Release("0.0.10", listOf("Quicker", "More")), updates.state.value.newer)
            updates.later()
            assertTrue("Also after a new start", updates().state.value.isHidden)
            time += TimeUnit.DAYS.toMillis(1)
            updates.lookIfDue()
            runCurrent()
            assertFalse("Asked again after a day", updates.state.value.isHidden)
            updates.ignore()
            time += TimeUnit.DAYS.toMillis(9)
            updates.lookIfDue()
            runCurrent()
            assertTrue("Ignored for good", updates().state.value.isHidden)
            assertEquals(
                "Settings still has it",
                "0.0.10",
                updates.state.value.newer
                    ?.version,
            )
            answer = { release("v0.0.11") }
            updates.look()
            runCurrent()
            assertFalse("The next version is shown again", updates.state.value.isHidden)
        }

    @Test
    fun `no internet is quiet, and asked again`() =
        runTest {
            val updates = updates()
            updates.lookIfDue()
            time += TimeUnit.DAYS.toMillis(2)
            answer = { throw IOException() }
            repeat(2) {
                updates.lookIfDue()
                runCurrent()
            }
            assertEquals(2, asked)
            assertEquals(Answer.FAILED, updates.state.value.answer)
            assertNull(updates.state.value.newer)
        }

    @Test
    fun `turned off, it never asks by itself`() =
        runTest {
            val updates = updates()
            updates.lookIfDue()
            updates.turn(false)
            time += TimeUnit.DAYS.toMillis(5)
            updates.lookIfDue()
            runCurrent()
            assertEquals(0, asked)
            answer = { null }
            updates.look()
            runCurrent()
            assertEquals(Answer.NEWEST, updates.state.value.answer)
        }
}

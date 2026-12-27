package com.wakit.app.split

import com.wakit.app.share.WhatsApp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SplitterTest : SplitterFixture() {
    @Test
    fun `all parts are made in order`() =
        runTest {
            val splitter = splitter()
            splitter.openVideo()
            splitter.start(Next.SEND, WhatsApp.REGULAR)
            advanceUntilIdle()
            assertEquals(listOf(1, 2, 3, 4), made)
            assertTrue(splitter.state.value.isReady)
            assertEquals(
                Next.SEND,
                splitter.state.value.job
                    ?.next,
            )
        }

    @Test
    fun `a stopped split continues, and finished parts stay`() =
        runTest {
            val first =
                splitter(maker = { job, part, out, progress ->
                    if (part.number == 3) CompletableDeferred<Unit>().await()
                    writes.make(job, part, out, progress)
                })
            first.openVideo()
            first.start(Next.SAVE)
            advanceUntilIdle()
            assertEquals(setOf(1, 2), first.state.value.done)
            made.clear()

            val second = splitter() // Android closed the app, and it opens again
            second.restore()
            advanceUntilIdle()
            assertEquals(setOf(1, 2), second.state.value.done)
            second.resume()
            advanceUntilIdle()
            assertEquals(listOf(3, 4), made)
            assertEquals(listOf("part 1", "part 2", "part 3", "part 4"), saved)
        }

    @Test
    fun `parts older than a day are removed`() =
        runTest {
            val first = splitter()
            first.openVideo()
            first.start(Next.SEND)
            advanceUntilIdle()
            val later = splitter(now = 1_000 + 24 * 60 * 60 * 1_000L)
            later.restore()
            advanceUntilIdle()
            assertNull(later.state.value.job)
            assertFalse(folder.exists())
        }

    @Test
    fun `cancel removes the unfinished part and keeps the others`() =
        runTest {
            val splitter =
                splitter(maker = { job, part, out, progress ->
                    writes.make(job, part, out, progress)
                    if (part.number == 2) CompletableDeferred<Unit>().await()
                })
            splitter.openVideo()
            splitter.start(Next.SEND)
            advanceUntilIdle()
            splitter.cancel()
            advanceUntilIdle()
            assertEquals(Work.Idle, splitter.state.value.work)
            assertNull(
                splitter.state.value.job
                    ?.next,
            )
            assertEquals(listOf("part-001.mp4"), parts(splitter))
        }

    @Test
    fun `a new length or quality makes all parts again`() =
        runTest {
            val splitter = splitter()
            splitter.openVideo()
            splitter.start(Next.SEND)
            advanceUntilIdle()
            val oldId =
                splitter.state.value.job
                    ?.id
            splitter.setLength(90_000)
            advanceUntilIdle()
            assertNotEquals(
                oldId,
                splitter.state.value.job
                    ?.id,
            )
            assertEquals(emptySet<Int>(), splitter.state.value.done)
            assertFalse("The old parts are gone", File(folder, "$oldId").exists())
            splitter.setQuality(Quality.P1080)
            splitter.start(Next.SEND)
            advanceUntilIdle()
            assertEquals(listOf(1, 2, 3, 4, 1, 2, 3), made)
        }

    @Test
    fun `the same length again keeps the parts`() =
        runTest {
            val splitter = splitter()
            splitter.openVideo()
            splitter.start(Next.SEND)
            advanceUntilIdle()
            splitter.setLength(60_000)
            assertTrue(splitter.state.value.isReady)
        }

    @Test
    fun `pressing twice makes each part once`() =
        runTest {
            val splitter = splitter()
            splitter.openVideo()
            splitter.start(Next.SEND)
            splitter.start(Next.SAVE)
            advanceUntilIdle()
            assertEquals(listOf(1, 2, 3, 4), made)
            assertEquals("the last wish counts", 4, saved.size)
        }
}

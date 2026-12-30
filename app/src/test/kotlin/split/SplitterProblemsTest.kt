package com.wakit.app.split

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SplitterProblemsTest : SplitterFixture() {
    @Test
    fun `a failed part is tried once more`() =
        runTest {
            val splitter =
                splitter(maker = { job, part, out, progress ->
                    val again = part.number in made
                    writes.make(job, part, out, progress)
                    if (part.number == 2 && !again) throw SplitException(Problem.FAILED)
                })
            splitter.openVideo()
            splitter.start(Next.SEND)
            advanceUntilIdle()
            assertEquals(listOf(1, 2, 2, 3, 4), made)
            assertTrue(splitter.state.value.isReady)
        }

    @Test
    fun `a part that fails twice says so, and Try again makes only what is missing`() =
        runTest {
            var broken = true // why: the phone recovers in the middle of the test
            val splitter =
                splitter(maker = { job, part, out, progress ->
                    if (part.number == 2 && broken) throw SplitException(Problem.FAILED)
                    writes.make(job, part, out, progress)
                })
            splitter.openVideo()
            splitter.start(Next.SEND)
            advanceUntilIdle()
            assertEquals(Work.Stopped(Problem.FAILED), splitter.state.value.work)
            assertEquals(setOf(1), splitter.state.value.done)
            broken = false
            splitter.start(Next.SEND)
            advanceUntilIdle()
            assertEquals(listOf(1, 2, 3, 4), made)
        }

    @Test
    fun `an error nobody thought of does not close the app`() =
        runTest {
            val splitter = splitter(maker = { _, _, _, _ -> throw OutOfMemoryError() })
            splitter.openVideo()
            splitter.start(Next.SEND)
            advanceUntilIdle()
            assertEquals(Work.Stopped(Problem.FAILED), splitter.state.value.work)
        }

    @Test
    fun `too little space is said first`() =
        runTest {
            val splitter = splitter(free = 1_000_000)
            splitter.openVideo()
            splitter.start(Next.SEND)
            advanceUntilIdle()
            val work = splitter.state.value.work as Work.Stopped
            assertEquals(Problem.NO_SPACE, work.problem)
            assertTrue(work.missingBytes > 0)
            assertEquals(emptyList<Int>(), made)
        }

    @Test
    fun `a late part of an old video is dropped`() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val splitter =
                splitter(maker = { job, part, out, progress ->
                    if (job.partMs == 60_000L) gate.await()
                    writes.make(job, part, out, progress)
                })
            splitter.openVideo()
            splitter.start(Next.SEND)
            advanceUntilIdle()
            splitter.setLength(180_000)
            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(emptySet<Int>(), splitter.state.value.done)
            assertEquals(Work.Idle, splitter.state.value.work)
        }

    @Test
    fun `a gallery that refuses keeps the parts`() =
        runTest {
            val splitter = splitter(saver = { throw IOException() })
            splitter.openVideo()
            splitter.start(Next.SAVE)
            advanceUntilIdle()
            assertEquals(Problem.CANNOT_SAVE, (splitter.state.value.work as Work.Stopped).problem)
            assertTrue(splitter.state.value.isReady)
            assertEquals(
                false,
                splitter.state.value.job
                    ?.saved,
            )
        }

    @Test
    fun `a broken job file is like no video`() =
        runTest {
            folder.mkdirs()
            listOf("", "{", "{\"id\":\"1\"}", "[1]").forEach { text ->
                File(folder, "job.json").writeText(text)
                assertNull(JobStore(folder).load())
            }
        }

    @Test
    fun `without its video, unfinished parts are not shown and not started`() =
        runTest {
            val maker =
                PartMaker { _, part, out, _ ->
                    if (part.number == 3) throw SplitException(Problem.VIDEO_GONE)
                    out.writeText("part ${part.number}")
                }
            val first = splitter(maker, canRead = { false })
            first.openVideo()
            first.start(Next.SEND)
            advanceUntilIdle()
            assertTrue("Lost in the middle of the work", first.state.value.isLost)

            var isThere = false // why: the person gives the access back
            val again = splitter(canRead = { isThere })
            again.restore()
            advanceUntilIdle()
            assertTrue(again.state.value.isLost)
            again.resume()
            advanceUntilIdle()
            assertEquals(emptyList<Int>(), made)

            isThere = true
            again.lookForVideo()
            again.resume()
            advanceUntilIdle()
            assertEquals("The finished parts stayed", listOf(3, 4), made)
        }

    @Test
    fun `without its video, finished parts stay, and a new length does not delete them`() =
        runTest {
            val first = splitter()
            first.openVideo()
            first.start(Next.SEND)
            advanceUntilIdle()
            val again = splitter(canRead = { false })
            again.restore()
            advanceUntilIdle()
            assertFalse(again.state.value.isLost)
            again.setLength(30_000)
            again.setQuality(Quality.P1080)
            advanceUntilIdle()
            assertTrue(again.state.value.isReady)
            assertEquals(4, parts(again).size)
        }

    @Test
    fun `parts that only wait go on after Android closed the app, and are not saved or sent`() =
        runTest {
            val never = CompletableDeferred<Unit>()
            val closed =
                splitter({ _, part, out, _ -> if (part.number == 2) never.await() else out.writeText("part") })
            closed.openVideo()
            closed.start(Next.KEEP)
            runCurrent()
            val again = splitter()
            again.restore()
            runCurrent()
            again.resume()
            runCurrent()
            assertEquals(listOf(2, 3, 4), made)
            assertTrue(again.state.value.isFresh)
            assertFalse("Nothing more to do", again.state.value.isWaiting)
            assertEquals(emptyList<String>(), saved)
        }
}

package com.wakit.app.split

import android.net.Uri
import androidx.core.net.toUri
import com.wakit.app.settings.Settings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SplitViewModelTest {
    @get:Rule val temporary = TemporaryFolder()
    private val thread = StandardTestDispatcher()
    private val first = "content://gallery/1".toUri()
    private val second = "content://gallery/2".toUri()
    private val splitter by lazy {
        Splitter(temporary.root, { _, _, _, _ -> }, { }, CoroutineScope(thread), thread, freeBytes = { Long.MAX_VALUE })
    }

    @Before
    fun setUp() = Dispatchers.setMain(thread)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun model(read: suspend (Uri) -> Video) =
        SplitViewModel(read, Job().apply { complete() }, splitter, MutableStateFlow(Settings(partSeconds = 90)))

    private fun video(uri: Uri) = Video("$uri", 205_000, VideoSize(1920, 1080))

    @Test
    fun `a video opens with the length from Settings`() =
        runTest(thread) {
            val model = model(::video)
            model.open(first)
            assertEquals(Opening.Now, model.opening.value)
            advanceUntilIdle()
            assertEquals(Opening.Done, model.opening.value)
            assertEquals(listOf(90_000L, 90_000L, 25_000L), lengths())
        }

    @Test
    fun `a video from the first screen is cut at once, and waits to be sent`() =
        runTest(thread) {
            val model = model(::video)
            model.open(first, cutsNow = true)
            advanceUntilIdle()
            assertEquals(
                Next.KEEP,
                splitter.state.value.job
                    ?.next,
            )
        }

    @Test
    fun `the video chosen last wins, also when the first one is slower`() =
        runTest(thread) {
            val slow = CompletableDeferred<Unit>()
            val model =
                model {
                    if (it == first) slow.await()
                    video(it)
                }
            model.open(first)
            advanceUntilIdle()
            model.open(second)
            slow.complete(Unit)
            advanceUntilIdle()
            assertEquals(
                "$second",
                splitter.state.value.job
                    ?.video
                    ?.uri,
            )
        }

    @Test
    fun `an error nobody thought of keeps the last video`() =
        runTest(thread) {
            val model = model { if (it == second) throw IllegalStateException("surprise") else video(it) }
            model.open(first)
            advanceUntilIdle()
            model.open(second)
            advanceUntilIdle()
            assertEquals(Opening.Failed(Problem.NOT_A_VIDEO), model.opening.value)
            assertEquals(
                "$first",
                splitter.state.value.job
                    ?.video
                    ?.uri,
            )
            model.close()
            assertEquals(Opening.Done, model.opening.value)
        }

    @Test
    fun `Back while a video opens drops it`() =
        runTest(thread) {
            val model = model { CompletableDeferred<Video>().await() }
            model.open(first)
            advanceUntilIdle()
            model.close()
            advanceUntilIdle()
            assertNull(splitter.state.value.job)
        }

    private fun lengths() =
        splitter.state.value.job
            ?.parts
            ?.map { it.lengthMs }
}

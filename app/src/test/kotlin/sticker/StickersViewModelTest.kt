package com.wakit.app.sticker

import android.graphics.Bitmap
import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import com.wakit.app.MainThread
import com.wakit.app.fit.samplePhoto
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StickersViewModelTest {
    @get:Rule val main = MainThread()

    @get:Rule val temp = TemporaryFolder()

    private val files = RuntimeEnvironment.getApplication().contentResolver
    private val saved = SavedStateHandle()
    private var cut: (Bitmap) -> Bitmap? = ::middleOf // why: each test has its own answer

    private fun model() =
        StickersViewModel(PackStore(File(temp.root, "stickers"), files, { cut(it) }), saved, main.thread)

    private fun photo(): Uri {
        val file = File(temp.root, "photo.png")
        file.outputStream().use { samplePhoto(60, 80).compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file.toUri()
    }

    private val broken = "file:///nothing.jpg".toUri()

    private fun test(body: suspend TestScope.() -> Unit) = runTest(main.thread, testBody = body)

    @Test
    fun `the photos that work make the pack, and the others are said`() =
        test {
            val model = model()
            model.add(listOf(broken, photo(), photo()), "My stickers")
            advanceUntilIdle()
            val state = model.state.value
            assertEquals(2, state.open?.stickers?.size)
            assertEquals(StickerResult.Broken(1), state.result)
            assertNull(state.adding)
        }

    @Test
    fun `only broken photos make no pack`() =
        test {
            val model = model()
            model.add(listOf(broken), "My stickers")
            advanceUntilIdle()
            assertEquals(emptyList<Pack>(), model.state.value.packs)
            assertNull(model.state.value.open)
        }

    @Test
    fun `more than 30 photos fill the pack, and the screen says so`() =
        test {
            val model = model()
            model.add(List(31) { photo() }, "My stickers")
            advanceUntilIdle()
            assertEquals(
                MOST_STICKERS,
                model.state.value.open
                    ?.stickers
                    ?.size,
            )
            assertEquals(StickerResult.Full, model.state.value.result)
        }

    @Test
    fun `a crop that is not finished is there after Android closed the app`() =
        test {
            val model = model()
            model.add(listOf(photo()), "My stickers")
            advanceUntilIdle()
            model.openCrop(checkNotNull(model.state.value.open).stickers[0])
            advanceUntilIdle()
            val look = Look(Shape.CIRCLE, 2f, 0.4f, 0.6f)
            model.setLook(look)

            val again = model()
            advanceUntilIdle()
            assertEquals(
                look,
                again.state.value.cropping
                    ?.look,
            )
            again.finishCrop()
            advanceUntilIdle()
            assertEquals(
                look,
                again.state.value.open
                    ?.stickers
                    ?.single()
                    ?.look,
            )
            assertNull(again.state.value.cropping)
        }

    @Test
    fun `the background goes away once, and stays when nothing stands out`() =
        test {
            var asked = 0 // why: counts
            cut = {
                asked++
                middleOf(it)
            }
            val model = model()
            model.add(listOf(photo()), "My stickers")
            advanceUntilIdle()

            fun now() = checkNotNull(model.state.value.cropping)

            suspend fun open() {
                model.openCrop(checkNotNull(model.state.value.open).stickers[0])
                advanceUntilIdle()
            }
            open()
            model.setLook(Look(Shape.CIRCLE, isCutOut = true))
            assertTrue(now().isCutting)
            advanceUntilIdle()
            assertEquals(30, now().shown.width)
            model.setLook(Look(Shape.CIRCLE))
            assertEquals(60, now().shown.width)
            model.setLook(Look(isCutOut = true))
            model.finishCrop()
            advanceUntilIdle()
            open()
            assertEquals(30, now().shown.width)
            assertEquals("It is kept, not made again", 1, asked)

            cut = { null }
            model.add(listOf(photo()), "")
            advanceUntilIdle()
            model.openCrop(checkNotNull(model.state.value.open).stickers[1])
            advanceUntilIdle()
            model.setLook(Look(Shape.SQUARE, isCutOut = true))
            advanceUntilIdle()
            assertEquals(StickerResult.NotCut, model.state.value.result)
            assertEquals(Look(Shape.SQUARE), now().look)
        }

    @Test
    fun `deleting a sticker or a pack leaves the others`() =
        test {
            val model = model()
            model.add(listOf(photo(), photo()), "My stickers")
            advanceUntilIdle()
            model.openCrop(checkNotNull(model.state.value.open).stickers[0])
            advanceUntilIdle()
            model.removeSticker()
            advanceUntilIdle()
            assertEquals(
                listOf(2),
                model.state.value.open
                    ?.stickers
                    ?.map { it.id },
            )
            model.deletePack()
            advanceUntilIdle()
            assertEquals(emptyList<Pack>(), model.state.value.packs)
        }

    @Test
    fun `a stop keeps the stickers that are made`() =
        test {
            val model = model()
            val watch = launch { model.state.first { it.open?.stickers?.size == 2 }.also { model.stopAdding() } }
            model.add(List(5) { photo() }, "My stickers")
            advanceUntilIdle()
            watch.join()
            val state = model.state.value
            assertTrue("${state.open?.stickers?.size}", checkNotNull(state.open).stickers.size in 2..3)
            assertNull(state.adding)
            assertNull(state.result)
        }
}

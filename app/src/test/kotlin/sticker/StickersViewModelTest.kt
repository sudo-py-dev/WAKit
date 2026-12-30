package com.wakit.app.sticker

import android.graphics.Bitmap
import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import com.wakit.app.MainThread
import com.wakit.app.fit.samplePhoto
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
        StickersViewModel(
            PackStore(File(temp.root, "stickers"), files, {
                cut(it)
            }),
            saved,
            main.thread,
            { "" },
            { throw NotTaken(Why.BROKEN) },
        )

    private fun photo(): Uri {
        val file = File(temp.root, "photo.png")
        file.outputStream().use { samplePhoto(60, 80).compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file.toUri()
    }

    private fun test(body: suspend TestScope.() -> Unit) = runTest(main.thread, testBody = body)

    /** Chosen, checked and added, as a person does it. */
    private fun TestScope.add(
        model: StickersViewModel,
        photos: List<Uri>,
    ) {
        model.import.look(photos, Source.PHOTOS)
        advanceUntilIdle()
        model.import.add { "My stickers" }
        advanceUntilIdle()
    }

    @Test
    fun `a crop that is not finished is there after Android closed the app`() =
        test {
            val model = model()
            add(model, listOf(photo()))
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
            add(model, listOf(photo()))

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
            add(model, listOf(photo()))
            model.openCrop(checkNotNull(model.state.value.open).stickers[1])
            advanceUntilIdle()
            model.setLook(Look(Shape.SQUARE, isCutOut = true))
            advanceUntilIdle()
            assertEquals(StickerResult.NOT_CUT, model.state.value.result)
            assertEquals(Look(Shape.SQUARE), now().look)
        }

    @Test
    fun `deleting a sticker or a pack leaves the others`() =
        test {
            val model = model()
            add(model, listOf(photo(), photo()))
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
}

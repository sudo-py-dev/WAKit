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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StickerImportTest {
    @get:Rule val main = MainThread()

    @get:Rule val temp = TemporaryFolder()

    private val saved = SavedStateHandle()
    private val store by lazy {
        PackStore(File(temp.root, "stickers"), RuntimeEnvironment.getApplication().contentResolver, ::middleOf)
    }
    private val picture =
        ByteArrayOutputStream()
            .also { samplePhoto(60, 80).compress(Bitmap.CompressFormat.PNG, 100, it) }
            .toByteArray()

    /** "move" and "still" are Telegram files, and all else is none. */
    private fun convert(uri: Uri): Converted {
        val name = "$uri"
        if ("zip" in name) throw NotTaken(Why.ARCHIVE)
        return Converted(name, picture, isMoving = "move" in name)
    }

    private fun model() = StickersViewModel(store, saved, main.thread, { "$it" }, ::convert)

    private fun files(
        name: String,
        count: Int,
    ) = List(count) { "$name$it".toUri() }

    private fun photo(): Uri {
        val file = File(temp.root, "photo.png")
        file.writeBytes(picture)
        return file.toUri()
    }

    private fun StickersViewModel.check() = checkNotNull(state.value.check)

    private fun packs() = store.packs.value

    private fun test(body: suspend TestScope.() -> Unit) = runTest(main.thread, testBody = body)

    @Test
    fun `nothing is in a pack before Add, and what was left out stays out`() =
        test {
            val model = model()
            model.import.look(List(3) { photo() }, Source.PHOTOS)
            advanceUntilIdle()
            assertEquals(3, model.check().chosen.size)
            assertEquals(emptyList<Pack>(), packs())
            model.import.toggle(model.check().drafts[1])
            model.import.add { "New" }
            advanceUntilIdle()
            assertEquals(2, packs().single().stickers.size)
            assertEquals("The new pack opens", packs().single(), model.state.value.open)
            assertNull(model.state.value.check)
        }

    @Test
    fun `a file that does not open says why, and the others go on`() =
        test {
            val model = model()
            model.import.look(files("zip", 1) + files("still", 2), Source.TELEGRAM)
            advanceUntilIdle()
            assertEquals(listOf("zip0" to Why.ARCHIVE), model.check().broken.map { it.name to it.why })
            model.import.add { "New" }
            advanceUntilIdle()
            assertEquals(2, packs().single().stickers.size)

            model.import.look(listOf("file:///nothing.jpg".toUri()), Source.PHOTOS)
            advanceUntilIdle()
            assertEquals(
                Why.BROKEN,
                model
                    .check()
                    .broken
                    .single()
                    .why,
            )
            assertEquals(emptyList<Draft>(), model.check().good)
        }

    @Test
    fun `moving and still ones get a pack each`() =
        test {
            val model = model()
            model.import.look(files("move", 4) + files("still", 3), Source.TELEGRAM)
            advanceUntilIdle()
            model.import.add { "Pack ${packs().size}" }
            advanceUntilIdle()
            assertEquals(setOf(true to 4, false to 3), packs().map { it.isAnimated to it.stickers.size }.toSet())
            assertNull("The list shows both", model.state.value.openId)
        }

    @Test
    fun `more than 30 go on in a new pack`() =
        test {
            val model = model()
            model.import.look(files("still", 28), Source.TELEGRAM)
            advanceUntilIdle()
            model.import.add { "First" }
            advanceUntilIdle()
            model.import.look(files("still", 5) + files("move", 1), Source.TELEGRAM)
            advanceUntilIdle()
            assertEquals("The open pack is suggested", packs().single().id, model.check().packId)
            model.import.add { "Next" }
            advanceUntilIdle()
            assertEquals(listOf(30, 3, 1), packs().sortedByDescending { it.stickers.size }.map { it.stickers.size })
        }

    @Test
    fun `an empty pack takes the other kind`() =
        test {
            val model = model()
            model.import.look(files("move", 1), Source.TELEGRAM)
            advanceUntilIdle()
            model.import.add { "First" }
            advanceUntilIdle()
            model.remove(packs().single().stickers[0])
            advanceUntilIdle()
            model.import.look(listOf(photo()), Source.PHOTOS)
            advanceUntilIdle()
            model.import.add { "Next" }
            advanceUntilIdle()
            assertEquals(false to 1, packs().single().run { isAnimated to stickers.size })
        }

    @Test
    fun `a stop keeps the stickers that are made, and the rest is still chosen`() =
        test {
            val model = model()
            model.import.look(files("still", 6), Source.TELEGRAM)
            advanceUntilIdle()
            val watch =
                launch {
                    store.packs
                        .first {
                            it.sumOf { pack ->
                                pack.stickers.size
                            } == 2
                        }.also { model.import.stop() }
                }
            model.import.add { "New" }
            advanceUntilIdle()
            watch.join()
            val made = packs().single().stickers.size
            assertTrue("$made", made in 2..3)
            assertEquals(6 - made, model.check().chosen.size)
            assertNull(model.state.value.result)
            model.import.add { "Another" }
            advanceUntilIdle()
            assertEquals("It goes on in the same pack", 6, packs().single().stickers.size)
        }

    @Test
    fun `what was chosen is there after Android closed the app`() =
        test {
            val model = model()
            model.import.look(files("still", 4), Source.TELEGRAM)
            advanceUntilIdle()
            model.import.toggle(model.check().drafts[3])

            val again = model()
            advanceUntilIdle()
            assertEquals(3, again.check().chosen.size)
            assertEquals(setOf(3), again.check().leftOut)
            again.import.close()
            val after = model()
            advanceUntilIdle()
            assertNull(after.state.value.check)
        }

    @Test
    fun `only 60 files at once, and the screen says so`() =
        test {
            val model = model()
            model.import.look(files("still", 61), Source.TELEGRAM)
            advanceUntilIdle()
            assertEquals(MOST_AT_ONCE, model.check().good.size)
            assertEquals(StickerResult.TOO_MANY, model.state.value.result)
        }

    @Test
    fun `a moving sticker opens big, and never the crop`() =
        test {
            val model = model()
            model.import.look(files("move", 1), Source.TELEGRAM)
            advanceUntilIdle()
            model.import.add { "New" }
            advanceUntilIdle()
            model.openCrop(checkNotNull(model.state.value.open).stickers[0])
            advanceUntilIdle()
            assertNotNull(model.state.value.open)
            assertNull(model.state.value.cropping)
        }
}

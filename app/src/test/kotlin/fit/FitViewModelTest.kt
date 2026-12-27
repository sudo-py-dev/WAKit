package com.wakit.app.fit

import android.graphics.Bitmap
import android.provider.MediaStore
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import com.wakit.app.MainThread
import com.wakit.app.share.Album
import com.wakit.app.share.TestGallery
import com.wakit.app.share.WhatsApp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FitViewModelTest {
    @get:Rule val main = MainThread()

    @get:Rule val temp = TemporaryFolder()

    private val files = RuntimeEnvironment.getApplication().contentResolver
    private val gallery = Robolectric.setupContentProvider(TestGallery::class.java, MediaStore.AUTHORITY)
    private val saved = SavedStateHandle()
    private val folder by lazy { File(temp.root, "fit") }

    private fun model() = FitViewModel(FitStore(folder, files), Album(files), saved, main.thread, { 7 })

    private fun photo(name: String = "a.png") =
        File(temp.root, name).also { file ->
            file.outputStream().use { samplePhoto(400, 300).compress(Bitmap.CompressFormat.PNG, 100, it) }
        }

    private fun test(body: suspend TestScope.() -> Unit) = runTest(main.thread, testBody = body)

    @Test
    fun `a photo and its background are there after Android closed the app`() =
        test {
            val model = model()
            model.open(photo().toUri())
            advanceUntilIdle()
            model.setBack(Back.BLACK)
            advanceUntilIdle()
            photo().delete()

            val again = model()
            advanceUntilIdle()
            assertEquals(FitStage.READY, again.state.value.stage)
            assertEquals(Back.BLACK, again.state.value.back)
            assertNotNull(again.state.value.page)
        }

    @Test
    fun `a broken photo is said, and does not take the place of the last one`() =
        test {
            val model = model()
            model.open(photo().toUri())
            advanceUntilIdle()
            model.open(File(temp.root, "b.jpg").apply { writeText("not a photo") }.toUri())
            advanceUntilIdle()
            assertEquals(FitStage.FAILED, model.state.value.stage)
            assertTrue(FitStore(folder, files).read().width > 0)
        }

    @Test
    fun `Send prepares one file, and Save puts one in the gallery`() =
        test {
            val model = model()
            model.open(photo().toUri())
            advanceUntilIdle()
            model.prepare(WhatsApp.BUSINESS)
            model.prepare(WhatsApp.BUSINESS)
            advanceUntilIdle()
            val sent = model.state.value.result as FitResult.ToSend
            assertEquals(WhatsApp.BUSINESS, sent.with)
            assertTrue(sent.file.length() > 1_000)
            model.onResultShown()
            model.save()
            advanceUntilIdle()
            assertEquals(FitResult.Saved, model.state.value.result)
            assertEquals(1, gallery.rows.size)
        }

    @Test
    fun `Back takes the copy away`() =
        test {
            val model = model()
            model.open(photo().toUri())
            advanceUntilIdle()
            model.close()
            advanceUntilIdle()
            assertEquals(FitStage.EMPTY, model.state.value.stage)
            assertFalse(folder.exists())
        }
}

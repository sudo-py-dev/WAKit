package com.wakit.app.quick

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.provideContent
import com.wakit.app.Screen
import com.wakit.app.status.FoundStatuses
import com.wakit.app.status.sampleStatuses
import com.wakit.app.ui.sampleFrame
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StatusWidgetTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val picture = sampleFrame(0).asAndroidBitmap()

    private class Shows(
        private val news: News,
    ) : GlanceAppWidget() {
        override val sizeMode = StatusWidget().sizeMode

        override suspend fun provideGlance(
            context: Context,
            id: GlanceId,
        ) = provideContent { Content(news, context) }
    }

    @Test
    fun `the widget counts what is not saved, and shows the newest of it`() =
        runTest {
            val statuses = sampleStatuses(14)
            var shown = "" // why: the picture that was asked for
            val news =
                StatusNews({ FoundStatuses(statuses, emptyList()) }, StandardTestDispatcher(testScheduler)) {
                    shown = it.link
                    picture
                }
            news.look()
            assertEquals(News(statuses.count { !it.isSaved }, picture), news.now.value)
            assertEquals(statuses.first { !it.isSaved }.link, shown)
        }

    @Test
    fun `without the folder the widget has no number`() =
        runTest {
            val io = StandardTestDispatcher(testScheduler)
            listOf({ throw IOException() }, { throw SecurityException() }, { null }).forEach { find ->
                val news = StatusNews(find, io) { picture }
                news.look()
                assertEquals(News(null), news.now.value)
            }
        }

    @Test
    fun `the widget says it at each size`() =
        runTest {
            RuntimeEnvironment.setQualifiers("xhdpi")
            assertEquals(listOf("11", "not saved yet", "See them"), words(News(11, picture), "wide", 300, 130))
            assertEquals(listOf("11 not saved yet"), words(News(11, picture), "row", 260, 60))
            assertEquals(listOf("11", "not saved yet"), words(News(11, picture), "middle", 260, 100))
            assertEquals(emptyList<String>(), words(News(11, picture), "square", 140, 140))
            assertEquals(emptyList<String>(), words(News(3, picture), "tiny", 60, 60))
            assertEquals(3, words(News(128, null), "many", 300, 130).size)
            assertEquals("Nothing to save", words(News(0), "none", 300, 130).first())
            assertEquals("Open", words(News(null), "no-folder", 300, 130).last())
            words(News(null), "no-folder-row", 260, 60)
        }

    @Test
    fun `the widget in Hebrew`() =
        runTest {
            RuntimeEnvironment.setQualifiers("iw-ldrtl-xhdpi")
            assertEquals(3, words(News(5, picture), "hebrew", 300, 130).size)
            words(News(null), "hebrew-no-folder", 260, 130)
        }

    @Test
    fun `a long press opens four tools, and no app can open another screen`() {
        showJumps(context)
        val shown = context.getSystemService(ShortcutManager::class.java).dynamicShortcuts.sortedBy { it.rank }
        assertEquals(listOf("Split video", "Status saver", "Clean up", "Stickers"), shown.map { "${it.shortLabel}" })
        assertEquals(
            listOf(Screen.SPLIT, Screen.STATUS, Screen.CLEAN, Screen.STICKERS),
            shown.map { it.intent?.jump() },
        )
        assertNull("The deleted messages are private", jumpTo(context, Screen.EXTRA).jump())
        assertNull(Intent("com.wakit.app.SHOW_").jump())
        assertNull(Intent().jump())
    }

    /** Its texts. It also draws it to `build/pictures/widget`. */
    private suspend fun words(
        news: News,
        name: String,
        width: Int,
        height: Int,
    ): List<String> {
        val views = Shows(news).compose(context, size = DpSize(width.dp, height.dp))
        val density = context.resources.displayMetrics.density
        val (wide, high) = (width * density).toInt() to (height * density).toInt()
        val view = views.apply(context, FrameLayout(context))
        view.measure(
            MeasureSpec.makeMeasureSpec(wide, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(high, MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, wide, high)
        val drawn = createBitmap(wide, high).also { view.draw(Canvas(it)) }
        val file = File(System.getProperty("pictures"), "widget/$name.png")
        file.parentFile?.mkdirs()
        file.outputStream().use { drawn.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return view
            .everything()
            .filterIsInstance<TextView>()
            .map { "${it.text}" }
            .filter(String::isNotBlank)
            .toList()
    }

    private fun View.everything(): Sequence<View> {
        val inside = (this as? ViewGroup)?.let { group -> (0 until group.childCount).map(group::getChildAt) }.orEmpty()
        return sequenceOf(this) + inside.asSequence().flatMap { it.everything() }
    }
}

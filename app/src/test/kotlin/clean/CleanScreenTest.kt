package com.wakit.app.clean

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp
import com.wakit.app.ui.theme.AppTheme
import com.wakit.app.ui.theme.Appearance
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

fun sampleFiles(): List<WhatsAppFile> {
    val folders =
        listOf(
            "WhatsApp Video" to "mp4",
            "WhatsApp Images" to "jpg",
            "WhatsApp Documents" to "pdf",
            "WhatsApp Voice Notes" to "opus",
        )
    return List(24) {
        val (folder, ending) = folders[it % 4]
        val mime = listOf("video/mp4", "image/jpeg", "application/pdf", "audio/ogg")[it % 4]
        val changed = 1_700_000_000_000 + it * 90_000_000L
        WhatsAppFile(
            "id$it",
            folder,
            "$folder/long file name number $it.$ending",
            40_000_000L / (it + 1),
            changed,
            mime,
            "link$it",
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1200dp")
class CleanScreenTest {
    @get:Rule val compose = createComposeRule()

    private val files = sampleFiles().filter { it.kind == Kind.PHOTOS }
    private var state by mutableStateOf(
        CleanState(WhatsApp.REGULAR, Stage.READY, files, listOf(files.take(3))),
    )
    private val actions =
        CleanActions(
            onToggle = { state = state.copy(chosen = state.chosen + it) },
            onChooseOnly = { state = state.copy(chosen = it.toSet()) },
        )
    private var back: () -> Unit = {}

    private fun show() =
        compose.setContent {
            val owner = LocalOnBackPressedDispatcherOwner.current
            back = { owner?.onBackPressedDispatcher?.onBackPressed() }
            AppTheme(Appearance.LIGHT) { CleanScreen(state, listOf(WhatsApp.REGULAR), actions) }
        }

    @Test
    fun `oldestCopyStays, and choosing all takes only its copies`() {
        show()
        compose.onNodeWithText("The same file twice").performClick()
        assertEquals("Nothing is chosen before", emptySet<String>(), state.chosen)
        compose.onNodeWithContentDescription(files[0].name, substring = true).performClick()
        assertEquals(emptySet<String>(), state.chosen)
        compose.onNodeWithText("Choose all").performClick()
        assertEquals(setOf(files[1].id, files[2].id), state.chosen)
    }

    @Test
    fun `Back closes one thing at a time`() {
        show()
        compose.onNodeWithText("Biggest files").performScrollTo().performClick()
        compose.onNodeWithContentDescription(files[0].name, substring = true).performClick()
        compose.onNodeWithText("1 chosen").assertIsDisplayed()
        compose.runOnUiThread { back() }
        compose.onNodeWithText("Biggest files").assertIsDisplayed()
        assertEquals(emptySet<String>(), state.chosen)
        compose.runOnUiThread { back() }
        compose.onNodeWithText("Clean up").assertIsDisplayed()
    }

    @Test
    fun `old junk is one press away, and Scan again looks at all photos`() {
        val asked = mutableListOf<Boolean>()
        compose.setContent {
            AppTheme(Appearance.LIGHT) {
                CleanScreen(state, listOf(WhatsApp.REGULAR), CleanActions(onFindJunk = { asked += it }))
            }
        }
        compose.onNodeWithText("Find old junk").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Scan again").performClick()
        assertEquals(listOf(false, true), asked)
    }

    @Test
    fun `a file can be deleted for good from a list, after a question`() {
        val deleted = mutableListOf<Set<String>>()
        state = state.copy(chosen = setOf(files[0].id, files[1].id))
        compose.setContent {
            AppTheme(Appearance.LIGHT) {
                FilesScreen(Shelf.PHOTOS, state, CleanActions(onDeleteForever = { deleted += it })) {}
            }
        }
        compose.onNodeWithText("Delete 2").performClick()
        compose.onNodeWithText("This cannot be undone.").assertIsDisplayed()
        assertEquals("Nothing goes before the question is answered", 0, deleted.size)
        compose.onNode(hasText("Delete")).performClick()
        assertEquals(listOf(setOf(files[0].id, files[1].id)), deleted)
    }

    @Test
    fun `fullPhoneOffersEmpty, and says that it cannot be undone`() {
        val deleted = mutableListOf<Set<String>>()
        state = state.copy(bin = listOf(BinFile(files[0], System.currentTimeMillis())))
        compose.setContent {
            AppTheme(Appearance.LIGHT) { BinScreen(state, CleanActions(onDeleteForever = { deleted += it })) {} }
        }
        compose.onNodeWithText("Empty bin").performClick()
        compose.onNodeWithText("This cannot be undone.").assertIsDisplayed()
        assertEquals(0, deleted.size)
        compose.onNode(hasText("Delete")).performClick()
        assertEquals(listOf(setOf(files[0].id)), deleted)
    }

    @Test
    fun `what is chosen in the bin can be restored or deleted, and Choose all works both ways`() {
        val done = mutableListOf<String>()
        state = state.copy(bin = files.map { BinFile(it, System.currentTimeMillis()) })
        val inBin =
            CleanActions(
                onChooseOnly = { state = state.copy(chosen = it.toSet()) },
                onRestore = { done += "restored" },
                onDeleteForever = { done += "deleted ${it.size}" },
            )
        compose.setContent { AppTheme(Appearance.LIGHT) { BinScreen(state, inBin) {} } }
        compose.onNodeWithText("Choose all").performClick()
        compose.onNodeWithText("Restore ${files.size}").performClick()
        compose.onNodeWithText("Delete ${files.size}").performClick()
        assertEquals("Deleting asks first", listOf("restored"), done)
        compose.onNode(hasText("Delete")).performClick()
        assertEquals(listOf("restored", "deleted ${files.size}"), done)
        compose.onNodeWithText("Choose all").performClick()
        assertEquals(emptySet<String>(), state.chosen)
        compose.onNodeWithText("Empty bin").assertIsDisplayed()
    }

    @Test
    fun `only kinds that have files are shown, and a press opens them`() {
        show()
        compose.onNodeWithText("Voice and audio").assertDoesNotExist()
        compose.onNodeWithText("Photos").performScrollTo().performClick()
        compose.onNodeWithContentDescription(files[0].name, substring = true).assertIsDisplayed()
    }
}

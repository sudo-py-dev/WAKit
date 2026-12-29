package com.wakit.app.clean

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1200dp")
class PreviewTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `every kind of file in the cleaner has a way to be seen`() {
        assertEquals(PreviewKind.PICTURE, previewKindOf("image/jpeg", "IMG-1.jpg"))
        assertEquals(PreviewKind.VIDEO, previewKindOf("video/mp4", "VID-1.mp4"))
        assertEquals(PreviewKind.SOUND, previewKindOf("audio/ogg", "PTT-1.opus"))
        assertEquals(PreviewKind.PAGE, previewKindOf("application/pdf", "letter.pdf"))
        assertEquals(PreviewKind.TEXT, previewKindOf("text/plain", "notes.txt"))
        assertEquals(PreviewKind.TEXT, previewKindOf("application/octet-stream", "list.csv"))
        assertEquals(PreviewKind.OTHER, previewKindOf("application/zip", "pack.zip"))
    }

    @Test
    fun `a PDF is known by its name, even when Android calls it anything`() {
        assertEquals(PreviewKind.PAGE, previewKindOf("application/octet-stream", "LETTER.PDF"))
    }

    @Test
    fun `the eye on a document opens it big, and Back goes back to the list`() {
        val file = document()
        compose.setContent {
            AppTheme(Appearance.LIGHT) {
                FilesScreen(Shelf.DOCUMENTS, stateWith(file), CleanActions(), onClose = {})
            }
        }
        compose.onAllNodesWithContentDescription("Preview").onFirst().performClick()
        compose.onNodeWithText(file.name).assertIsDisplayed()
        compose.onNodeWithText("Open in another app").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Choose all").assertIsDisplayed()
    }

    @Test
    fun `every photo of the grid has an eye of its own`() {
        val photos = sampleFiles().filter { it.kind == Kind.PHOTOS }.take(2)
        compose.setContent {
            AppTheme(Appearance.LIGHT) {
                FilesScreen(Shelf.PHOTOS, stateWith(*photos.toTypedArray()), CleanActions(), onClose = {})
            }
        }
        assertEquals(photos.size, compose.onAllNodesWithContentDescription("Preview").fetchSemanticsNodes().size)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun `on a narrow phone the row still has its eye`() {
        val file = document()
        compose.setContent {
            AppTheme(Appearance.LIGHT) {
                FilesScreen(Shelf.DOCUMENTS, stateWith(file), CleanActions(), onClose = {})
            }
        }
        compose.onAllNodesWithContentDescription("Preview").onFirst().assertExists()
        compose.onNodeWithText(file.name, substring = true).assertIsDisplayed()
    }

    private fun document() =
        WhatsAppFile(
            "doc1",
            "WhatsApp Documents",
            "WhatsApp Documents/letter.pdf",
            4_000L,
            1_700_000_000_000L,
            "application/pdf",
            "link-doc1",
        )

    private fun stateWith(vararg files: WhatsAppFile) =
        CleanState(WhatsApp.REGULAR, Stage.READY, files.toList(), listOf(files.toList()))
}

package com.wakit.app.status

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp
import com.wakit.app.ui.theme.AppTheme
import com.wakit.app.ui.theme.Appearance
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

fun sampleStatuses(count: Int) =
    List(count) { Status("link$it", "$it.jpg", it % 3 == 1, 100_000L * it, isSaved = it % 5 == 2, id = "$it") }

@RunWith(RobolectricTestRunner::class)
class StatusScreenTest {
    @get:Rule val compose = createComposeRule()

    private var state by mutableStateOf(StatusState(WhatsApp.REGULAR, Stage.READY, sampleStatuses(5)))
    private val saved = mutableListOf<Status>()
    private val actions =
        StatusActions(
            onToggle = { state = state.copy(chosen = state.chosen + it.link) },
            onSave = { saved += it },
        )

    @Test
    fun `hold chooses, then a tap chooses more, and Save takes them all`() {
        compose.setContent { AppTheme(Appearance.LIGHT) { StatusScreen(state, emptyList(), actions) } }
        compose.onAllNodesWithContentDescription("Photo")[0].performTouchInput { longClick() }
        compose.onNodeWithText("1 chosen").assertIsDisplayed()
        compose.onAllNodesWithContentDescription("Video")[0].performClick()
        compose.onNodeWithText("Save 2").performClick()
        assertEquals(listOf("0.jpg", "1.jpg"), saved.map { it.name })
    }

    @Test
    fun `a tap opens it, it stays open after Android closed the app, and a saved one says so`() {
        val tester = StateRestorationTester(compose)
        tester.setContent { AppTheme(Appearance.LIGHT) { StatusScreen(state, emptyList(), actions) } }
        compose.onAllNodesWithContentDescription("Photo, Saved").onFirst().performClick()
        compose.onNodeWithText("3 of 5").assertIsDisplayed()
        tester.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("3 of 5").assertIsDisplayed()
        compose.onNodeWithText("Saved").assertIsNotEnabled()
    }

    @Test
    fun `a status that expires while it is open closes, and nothing breaks`() {
        compose.setContent { AppTheme(Appearance.LIGHT) { StatusScreen(state, emptyList(), actions) } }
        compose.onAllNodesWithContentDescription("Photo").onFirst().performClick()
        compose.onNodeWithText("1 of 5").assertIsDisplayed()
        state = state.copy(new = state.new.drop(1))
        compose.onNodeWithText("Status saver").assertIsDisplayed()
    }
}

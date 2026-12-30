package com.wakit.app.deleted

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.wakit.app.ui.theme.AppTheme
import com.wakit.app.ui.theme.Appearance
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DeletedScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `a chat opens at the message found, and Back goes to the same search`() {
        val messages = List(60) { Message("a", "Dana", "Dana", it * 60_000L, "Message number $it.") }
        val kept = Kept(messages.reversed().map { Deleted(it, null) }, emptyList())
        var back: () -> Unit = {} // why: the screen gives it
        compose.setContent {
            val owner = LocalOnBackPressedDispatcherOwner.current
            back = { owner?.onBackPressedDispatcher?.onBackPressed() }
            AppTheme(Appearance.LIGHT) { DeletedScreen(true, kept, DeletedActions()) }
        }
        compose.onNode(hasSetTextAction()).performTextInput("number 7.")
        compose.onNodeWithText("Dana", substring = true).performClick()
        compose.onNodeWithText("Message number 7.").assertIsDisplayed()
        compose.runOnUiThread { back() }
        compose.onNodeWithText("number 7.").assertIsDisplayed()
    }
}

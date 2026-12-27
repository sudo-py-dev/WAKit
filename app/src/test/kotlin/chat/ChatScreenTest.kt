package com.wakit.app.chat

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.wakit.app.ui.theme.AppTheme
import com.wakit.app.ui.theme.Appearance
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ChatScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `says what is missing before WhatsApp opens, and keeps what was typed`() {
        val opened = mutableListOf<Pair<String, String>>()
        val tester = StateRestorationTester(compose)
        tester.setContent {
            AppTheme(Appearance.LIGHT) { ChatScreen("IL", {}) { digits, message -> opened += digits to message } }
        }
        compose.onNodeWithText("Open chat").performClick()
        compose.onNodeWithText("Type the phone number first.").assertIsDisplayed()
        compose.onNodeWithText("Phone number").performTextInput("050234")
        compose.onNodeWithText("This is not a full number in Israel.", substring = true).assertIsDisplayed()
        assertEquals(0, opened.size)
        compose.onNodeWithText("050234").performTextInput("5678")
        compose.onNodeWithText("Message (optional)").performTextInput("Hi & hello ")
        tester.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Open chat").performClick()
        assertEquals(1, opened.size)
        assertEquals("Hi & hello", opened.single().second)
    }

    @Test
    fun `another country is found and chosen`() {
        compose.setContent { AppTheme(Appearance.LIGHT) { ChatScreen("IL", {}) { _, _ -> } } }
        compose.onNodeWithText("Israel", substring = true).performClick()
        compose.onNodeWithText("Search").performTextInput("franc")
        compose.onNodeWithText("France").performClick()
        compose.onNodeWithText("France", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Israel", substring = true).assertDoesNotExist()
    }
}

package com.wakit.app.secure

import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-w411dp-h891dp")
class LockTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `a short way out stays open, a long one locks`() {
        var time = 0L // why: the test turns the clock
        val lock = AppLock(rest = 30) { time }
        assertFalse("It starts locked", lock.isOpen)
        lock.opened()
        lock.left()
        time = 29
        lock.back()
        assertTrue(lock.isOpen)
        lock.left()
        time = 59
        lock.back()
        assertFalse(lock.isOpen)
    }

    @Test
    fun `locked shows no message, asks again, and lets go back`() {
        val lock = AppLock()
        val pressed = mutableListOf<String>()
        compose.setContent {
            LockGate(lock, "Deleted messages", { pressed += "back" }, { pressed += "ask" }) {
                var query by rememberSaveable { mutableStateOf("") }
                Text("A private message")
                TextField(query, { query = it })
            }
        }
        compose.onNodeWithText("A private message").assertDoesNotExist()
        compose.onNodeWithText("Unlock").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.runOnIdle { assertEquals("Once by itself", listOf("ask", "ask", "back"), pressed) }
        compose.runOnIdle { lock.opened() }
        compose.onNode(hasSetTextAction()).performTextInput("half a word")
        compose.onNodeWithText("A private message").assertExists()
    }

    @Test
    fun `who comes back later does not see the messages, not even for a moment`() {
        var time = 0L // why: the test turns the clock
        val lock = AppLock(rest = 30) { time }
        lock.opened()
        lock.left()
        time = 60
        val drawn = mutableListOf<String>()
        compose.setContent { LockGate(lock, "Deleted messages", {}, {}) { drawn += "A private message" } }
        compose.runOnIdle { assertEquals(emptyList<String>(), drawn) }
    }
}

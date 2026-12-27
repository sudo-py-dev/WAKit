package com.wakit.app.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.wakit.app.split.SplitState
import com.wakit.app.split.sampleJob
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-w411dp-h891dp")
class HomeScreenTest {
    @get:Rule val compose = createComposeRule()

    private val pressed = mutableListOf<String>()
    private val actions =
        HomeActions(
            onSplit = { pressed += "split" },
            onLast = { pressed += "last" },
            onOpen = { pressed += it.name },
        )

    @Test
    fun `the last video is in the split card, and each opens its own`() {
        val job = sampleJob()
        val done = job.parts.map { it.number }.toSet()
        compose.setContent { HomeScreen(SplitState(job, done), actions) }
        compose.onNodeWithText("Parts are ready").performClick()
        compose.onNodeWithText("Split video").performTouchInput { click(topCenter + Offset(0f, 20f)) }
        compose.onNodeWithText("Status saver").performClick()
        assertEquals(listOf("last", "split", "STATUS"), pressed)
    }

    @Test
    fun `without a last video there is no strip for it`() {
        compose.setContent { HomeScreen(SplitState(), actions) }
        compose.onNodeWithText("Your last video").assertDoesNotExist()
    }
}

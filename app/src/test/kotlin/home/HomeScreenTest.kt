package com.wakit.app.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.wakit.app.clean.sampleFiles
import com.wakit.app.split.SplitState
import com.wakit.app.split.sampleJob
import com.wakit.app.status.sampleStatuses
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
    fun `the last video opens itself, and the button starts a new one`() {
        val job = sampleJob()
        val done = job.parts.map { it.number }.toSet()
        compose.setContent { HomeScreen(HomeState(SplitState(job, done)), actions) }
        compose.onNodeWithText("Parts are ready").performClick()
        compose.onNodeWithText("Split video").performTouchInput { click(topCenter + Offset(0f, 20f)) }
        compose.onNodeWithText("Status saver").performClick()
        assertEquals(listOf("last", "split", "STATUS"), pressed)
    }

    @Test
    fun `without a last video there is no strip for it`() {
        compose.setContent { HomeScreen(HomeState(), actions) }
        compose.onNodeWithText("Your last video").assertDoesNotExist()
    }

    @Test
    fun `the first screen says how many statuses wait, and how much space is used`() {
        val statuses = sampleStatuses(14)
        val waiting = statuses.count { !it.isSaved }
        compose.setContent { HomeScreen(HomeState(statuses = statuses, files = sampleFiles()), actions) }
        compose.onNodeWithText("$waiting not saved yet").performClick()
        compose.onNodeWithText("used by WhatsApp files").performClick()
        assertEquals(listOf("STATUS", "CLEAN"), pressed)
    }

    @Test
    fun `without a folder the first screen has no numbers`() {
        compose.setContent { HomeScreen(HomeState(), actions) }
        compose.onNodeWithText("Keep photos and videos from statuses").assertIsDisplayed()
        compose.onNodeWithText("Free space used by WhatsApp").assertIsDisplayed()
    }

    @Test
    fun `without a last video the whole stage starts a new one`() {
        compose.setContent { HomeScreen(HomeState(), actions) }
        compose.onNodeWithText("Long video to status parts").performClick()
        assertEquals(listOf("split"), pressed)
    }
}

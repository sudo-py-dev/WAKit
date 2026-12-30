package com.wakit.app.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.wakit.app.clean.sampleFiles
import com.wakit.app.split.Problem
import com.wakit.app.split.SplitActions
import com.wakit.app.split.SplitState
import com.wakit.app.split.Work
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
            split =
                SplitActions(
                    onSend = { pressed += "send" },
                    onSave = { pressed += "save" },
                    onCancel = { pressed += "stop" },
                ),
        )
    private val job = sampleJob()
    private val all = job.parts.map { it.number }.toSet()

    @Test
    fun `the last video opens itself, and the button starts a new one`() {
        compose.setContent { HomeScreen(HomeState(SplitState(job.copy(sent = 4), all)), actions) }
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

    @Test
    fun `one button splits, stops, and then sends`() {
        var last by mutableStateOf(SplitState(job, setOf(1), Work.Making(2, 0.4f))) // why: the work goes on
        compose.setContent { HomeScreen(HomeState(last), actions) }
        compose.onNodeWithText("Part 2 of 4").assertIsDisplayed()
        compose.onNodeWithText("Stop, 35%").performClick()
        compose.runOnIdle { last = SplitState(job, all) }
        compose.onNodeWithText("4 parts are ready").performClick()
        compose.onNodeWithText("Send to WhatsApp").performClick()
        compose.onNodeWithContentDescription("Other video").performClick()
        compose.runOnIdle { last = SplitState(job.copy(sent = 4), all) }
        compose.onNodeWithText("Split video").performClick()
        assertEquals(listOf("stop", "last", "send", "split", "split"), pressed)
    }

    @Test
    fun `without WhatsApp the first screen saves to the gallery`() {
        compose.setContent { HomeScreen(HomeState(SplitState(job, all), hasWhatsApp = false), actions) }
        compose.onNodeWithText("Save to gallery").performClick()
        assertEquals(listOf("save"), pressed)
    }

    @Test
    fun `the first screen says why it stopped`() {
        val stopped = SplitState(job, setOf(1), Work.Stopped(Problem.NO_SPACE))
        compose.setContent { HomeScreen(HomeState(stopped), actions) }
        compose.onNodeWithText("Not enough space for this video", substring = true).performClick()
        assertEquals(listOf("last"), pressed)
    }
}

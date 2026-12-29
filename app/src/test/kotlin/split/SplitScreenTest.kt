package com.wakit.app.split

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.wakit.app.AppScreens
import com.wakit.app.Screen
import com.wakit.app.ScreenStack
import com.wakit.app.Shown
import com.wakit.app.clean.CleanActions
import com.wakit.app.settings.SettingsActions
import com.wakit.app.status.StatusActions
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-w411dp-h891dp")
class SplitScreenTest {
    @get:Rule val compose = createComposeRule()

    private val pressed = mutableListOf<String>()
    private val actions =
        SplitActions(
            onLength = { pressed += "length $it" },
            onQuality = { pressed += "quality $it" },
            onSend = { pressed += "send" },
            onSave = { pressed += "save" },
            onCancel = { pressed += "cancel" },
        )

    private fun show(
        state: SplitState,
        hasWhatsApp: Boolean = true,
    ) = compose.setContent { SplitScreen(Opening.Done, state, hasWhatsApp, actions) }

    @Test
    fun `one press sends all parts`() {
        show(SplitState(sampleJob()))
        compose.onNodeWithText("4 parts").assertIsDisplayed()
        compose.onNodeWithText("Send to WhatsApp").performClick()
        compose.onNodeWithText("90 s").performClick()
        assertEquals(listOf("send", "length 90000"), pressed)
    }

    @Test
    fun `no WhatsApp makes Save the main button`() {
        show(SplitState(sampleJob()), hasWhatsApp = false)
        compose.onNodeWithText("Send to WhatsApp").assertDoesNotExist()
        compose.onNodeWithText("Save to gallery").performClick()
        assertEquals(listOf("save"), pressed)
    }

    @Test
    fun `saved parts are not saved twice`() {
        show(SplitState(sampleJob().copy(saved = true)), hasWhatsApp = false)
        compose.onNodeWithText("Saved in Movies/WAKit").assertIsDisplayed()
        compose.onNodeWithText("Save to gallery").assertIsNotEnabled()
    }

    @Test
    fun `while it works there is only Cancel`() {
        show(SplitState(sampleJob(), setOf(1), Work.Making(2, 0.5f)))
        compose.onNodeWithText("Part 2 of 4").assertIsDisplayed()
        compose.onNodeWithText("60 s").assertDoesNotExist()
        compose.onNodeWithContentDescription("Part 1, 01:00, Ready").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(listOf("cancel"), pressed)
    }

    @Test
    fun `a swipe shows the next part, and the deck goes to the part that is made now`() {
        val state = mutableStateOf(SplitState(sampleJob()))
        compose.setContent { SplitScreen(Opening.Done, state.value, true, actions) }

        fun middleOf(part: Int) =
            compose
                .onNodeWithContentDescription("Part $part, ", substring = true)
                .fetchSemanticsNode()
                .boundsInRoot
                .center.x
        val front = middleOf(1)
        compose.onNodeWithContentDescription("Part 1, 01:00").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        assertEquals(front, middleOf(2), 1f)
        state.value = SplitState(sampleJob(), setOf(1, 2), Work.Making(3, 0.2f))
        compose.waitForIdle()
        assertEquals(front, middleOf(3), 1f)
    }

    @Test
    fun `another video can be chosen before and after, but not while it works`() {
        val state = mutableStateOf(SplitState(sampleJob()))
        compose.setContent { SplitScreen(Opening.Done, state.value, true, actions) }
        compose.onNodeWithText("Other video").assertIsDisplayed()
        state.value = SplitState(sampleJob(), work = Work.Making(1, 0f))
        compose.onNodeWithText("Other video").assertDoesNotExist()
        state.value = SplitState(sampleJob(), work = Work.Stopped(Problem.FAILED))
        compose.onNodeWithText("Other video").assertIsDisplayed()
    }

    @Test
    fun `too high quality offers the lower one`() {
        val job = sampleJob().copy(quality = Quality.ORIGINAL, next = Next.SEND)
        show(SplitState(job, work = Work.Stopped(Problem.TOO_SHARP)))
        compose.onNodeWithText("Use 1080p").performClick()
        assertEquals(listOf("quality P1080", "send"), pressed)
    }

    @Test
    fun `many parts are sent in groups`() {
        show(SplitState(sampleJob(minutes = 70).copy(sent = 30)))
        compose.onNodeWithText("Send 31 to 60").assertIsDisplayed()
    }

    @Test
    fun `the quality opens in place, and a press chooses it`() {
        show(SplitState(sampleJob()))
        compose.onNodeWithContentDescription("Video quality, 720p").performClick()
        val choice = compose.onNode(hasText("1080p") and hasClickAction())
        choice.performClick()
        assertEquals(listOf("quality P1080"), pressed)
        choice.assertDoesNotExist()
    }

    @Test
    fun `an open dialog and screen are there after rotation`() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            val stack =
                rememberSaveable(saver = ScreenStack.Saver) {
                    ScreenStack.startingWith(Screen.SPLIT)
                }
            AppScreens(
                stack,
                Shown(split = SplitState(sampleJob())),
                actions,
                StatusActions(),
                CleanActions(),
                SettingsActions(),
                {},
            ) {}
        }
        compose.onNodeWithText("Other").performClick()
        compose.onNodeWithText("Done").assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Done").performClick()
        assertEquals(listOf("length 60000"), pressed)
    }
}

fun sampleJob(minutes: Int = 0) =
    SplitJob(
        id = "1",
        video = Video("content://gallery/1", if (minutes > 0) minutes * 60_000L else 205_000, VideoSize(1920, 1080)),
        partMs = 60_000,
        quality = Quality.P720,
        createdAt = 0,
    )

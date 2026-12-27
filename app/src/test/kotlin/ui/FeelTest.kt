package com.wakit.app.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.wakit.app.split.Next
import com.wakit.app.split.Problem
import com.wakit.app.split.SplitState
import com.wakit.app.split.Work
import com.wakit.app.split.sampleJob
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FeelTest {
    @get:Rule val compose = createComposeRule()

    private val felt = mutableListOf<HapticFeedbackType>()
    private val finger =
        object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                felt += hapticFeedbackType
            }
        }

    @Test
    fun `a choice is felt once`() {
        var chosen by mutableStateOf("One") // why: a press changes it
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides finger) {
                Chips(listOf("One", "Two").map { Chip(it, it == chosen) { chosen = it } })
            }
        }
        compose.onNodeWithText("One").performClick()
        repeat(2) { compose.onNodeWithText("Two").performClick() }
        compose.runOnIdle { assertEquals(listOf(HapticFeedbackType.SegmentTick), felt) }
    }

    @Test
    fun `the end of work is felt, but not when the person stopped it`() {
        val job = sampleJob()
        val all = job.parts.map { it.number }.toSet()
        val busy = SplitState(job, work = Work.Making(1, 0f))
        var state by mutableStateOf(SplitState(job.copy(next = Next.SEND), all)) // why: the work goes on
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides finger) { FeelTheEnd(state.isBusy, state.isGood) }
        }
        val ends =
            listOf(
                SplitState(job),
                SplitState(job, all),
                SplitState(job, work = Work.Stopped(Problem.FAILED)),
                SplitState(job.copy(saved = true), all),
            )
        ends.forEach { end ->
            compose.runOnIdle { state = busy }
            compose.runOnIdle { state = end }
        }
        compose.runOnIdle { assertEquals(listOf(HapticFeedbackType.Reject, HapticFeedbackType.Confirm), felt) }
    }
}

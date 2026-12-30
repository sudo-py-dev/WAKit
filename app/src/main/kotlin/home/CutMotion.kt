package com.wakit.app.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import com.wakit.app.split.SplitState
import com.wakit.app.ui.theme.Motion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** What the last video is on the stage: one picture, strips that fill, or a hand of cards. */
internal enum class StageShape { WHOLE, STRIPS, CARDS }

internal val SplitState.shape
    get() =
        when {
            isFresh -> StageShape.CARDS
            isBusy && !isReady -> StageShape.STRIPS
            else -> StageShape.WHOLE
        }

/** How far the video is on its way from one [StageShape] to the next. Everything is from 0 to 1. */
@Stable
internal class CutMotion(
    private val first: Pair<String?, StageShape>,
) {
    /** How far the scissors are. */
    val cut = Animatable(0f)

    /** How far the strips are apart. */
    val apart = Animatable(if (first.second == StageShape.WHOLE) 0f else 1f)

    /** How far they became cards. */
    val cards = Animatable(if (first.second == StageShape.CARDS) 1f else 0f)

    val breath = Animatable(0f)

    val isWhole get() = cut.value == 0f && apart.value == 0f && cards.value == 0f

    private var shown = first // why: a new video starts whole, and what is there already does not move

    suspend fun show(
        id: String?,
        shape: StageShape,
    ) {
        val before = shown
        if (before == id to shape) return
        shown = id to shape
        breath.snapTo(0f)
        if (before.first != id) listOf(cut, apart, cards).forEach { it.snapTo(0f) }
        when (shape) {
            StageShape.WHOLE -> joinAgain()
            StageShape.STRIPS -> {
                cards.snapTo(0f)
                cut.animateTo(1f, tween(Motion.CUT_MS, easing = LinearEasing))
                apart.animateTo(1f, Motion.stage())
            }
            StageShape.CARDS -> {
                apart.animateTo(1f, Motion.stage())
                cards.animateTo(1f, Motion.stage())
                breath.animateTo(1f, tween(Motion.BREATHE_MS, easing = LinearEasing))
            }
        }
    }

    private suspend fun joinAgain() =
        coroutineScope {
            cut.snapTo(0f)
            launch { apart.animateTo(0f, Motion.stage()) }
            launch { cards.animateTo(0f, Motion.stage()) }
        }
}

@Composable
internal fun rememberCutMotion(state: SplitState): CutMotion {
    val id = state.job?.id
    val shape = state.shape
    val motion = remember { CutMotion(id to shape) }
    LaunchedEffect(motion, id, shape) { motion.show(id, shape) }
    return motion
}

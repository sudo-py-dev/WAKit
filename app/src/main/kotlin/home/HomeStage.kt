package com.wakit.app.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.wakit.app.R
import com.wakit.app.Screen
import com.wakit.app.split.Frame
import com.wakit.app.split.PartLines
import com.wakit.app.split.made
import com.wakit.app.ui.FeelTheEnd
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.atEdge
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Stage
import com.wakit.app.ui.theme.StageColors
import com.wakit.app.ui.theme.WhiteClock

/**
 * The last video, as big as the screen allows, with one line for each part. A new one is cut right here, and becomes a
 * hand of cards. A press on it opens it. [head] and [foot] keep the words away from the clock and the camera, not the picture.
 * [isLow]: the phone lies on its side, and the sign of the app gives way to the button.
 */
@Composable
internal fun HomeStage(
    state: HomeState,
    actions: HomeActions,
    shape: Shape,
    head: WindowInsets,
    foot: WindowInsets,
    isLow: Boolean = false,
) = StageColors {
    WhiteClock()
    val last = state.last
    val job = last.job
    val motion = rememberCutMotion(last)
    val headEnd = remember { mutableFloatStateOf(0f) }
    val footStart = remember { mutableFloatStateOf(0f) }
    FeelTheEnd(last.isBusy, last.isGood)
    Box(
        Modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Stage.glow, Stage.back)))
            .clickable(onClick = if (job == null) actions.onSplit else actions.onLast),
        propagateMinConstraints = true,
    ) {
        if (job != null) {
            Box(Modifier.matchParentSize()) {
                Frame(job, job.parts.first(), last.hasVideo, actions.split, ContentScale.Crop)
                CutVideo(last, motion, actions.split) { headEnd.floatValue..footStart.floatValue }
            }
        }
        Column(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterHorizontally) {
            Column(
                Modifier
                    .onPlaced { headEnd.floatValue = it.boundsInParent().bottom }
                    .background(Stage.head)
                    .windowInsetsPadding(head)
                    .padding(Space.l, Space.xs, Space.l, Space.l),
            ) {
                Title { actions.onOpen(Screen.SETTINGS) }
                if (job != null) PartLines(job.parts, last::made)
            }
            if (job == null) {
                // The sign of the app has empty space around it, that only the launcher needs
                val room = if (isLow) Modifier.weight(1f, fill = false) else Modifier
                Box(room.size(Size.stageSign), Alignment.Center) {
                    Image(
                        painterResource(R.drawable.ic_launcher_foreground),
                        null,
                        Modifier.requiredSize(Size.stageMin),
                    )
                }
            }
            Column(
                Modifier
                    .onPlaced { footStart.floatValue = it.boundsInParent().top }
                    .background(Stage.foot)
                    .windowInsetsPadding(foot)
                    .padding(Space.l, Space.xxl, Space.l, Space.l),
                Arrangement.spacedBy(Space.l),
            ) {
                StageWords(state)
                StageButtons(state, actions)
            }
        }
    }
}

@Composable
private fun Title(onSettings: () -> Unit) =
    Row(Modifier.fillMaxWidth().heightIn(min = Size.mainButton), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.app_name),
            Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
        )
        IconAction(R.drawable.ic_settings, stringResource(R.string.settings), Modifier.atEdge(end = true), onSettings)
    }

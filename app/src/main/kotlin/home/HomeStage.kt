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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.wakit.app.R
import com.wakit.app.Screen
import com.wakit.app.split.Frame
import com.wakit.app.split.PartLines
import com.wakit.app.split.SplitState
import com.wakit.app.split.made
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.atEdge
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Stage
import com.wakit.app.ui.theme.StageColors
import com.wakit.app.ui.theme.WhiteClock

/**
 * The last video, as big as the screen allows, with one line for each part. A press on it opens it, and the button
 * starts a new one. [head] and [foot] keep the words away from the clock and the camera, not the picture.
 * [isLow]: the phone lies on its side, and the sign of the app gives way to the button.
 */
@Composable
internal fun HomeStage(
    last: SplitState,
    actions: HomeActions,
    shape: Shape,
    head: WindowInsets,
    foot: WindowInsets,
    isLow: Boolean = false,
) = StageColors {
    WhiteClock()
    val job = last.job
    Box(
        Modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Stage.glow, Stage.back)))
            .clickable(onClick = if (job == null) actions.onSplit else actions.onLast),
        propagateMinConstraints = true,
    ) {
        if (job !=
            null
        ) {
            Box(
                Modifier.matchParentSize(),
            ) { Frame(job, job.parts.first(), last.hasVideo, actions.split, ContentScale.Crop) }
        }
        Column(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterHorizontally) {
            Column(
                Modifier.background(Stage.head).windowInsetsPadding(head).padding(Space.l, Space.xs, Space.l, Space.l),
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
                Modifier.background(Stage.foot).windowInsetsPadding(foot).padding(Space.l, Space.xxl, Space.l, Space.l),
                Arrangement.spacedBy(Space.l),
            ) {
                Words(last)
                MainButton(
                    R.drawable.ic_content_cut,
                    stringResource(R.string.split_video),
                    actions.onSplit,
                    colors = ButtonDefaults.buttonColors(Stage.main, Stage.onMain),
                )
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

@Composable
private fun Words(last: SplitState) {
    if (last.job == null) {
        return Text(
            stringResource(R.string.split_video_about),
            Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleLarge,
        )
    }
    val status =
        when {
            last.isBusy -> R.string.preparing
            last.isReady -> R.string.last_video_ready
            else -> R.string.last_video_not_ready
        }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.last_video), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(status), style = MaterialTheme.typography.bodyLarge)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), null)
    }
}

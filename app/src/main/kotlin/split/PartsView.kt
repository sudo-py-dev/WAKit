package com.wakit.app.split

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.wakit.app.R
import com.wakit.app.ui.BIG_TEXT
import com.wakit.app.ui.Chip
import com.wakit.app.ui.Chips
import com.wakit.app.ui.ChoiceCard
import com.wakit.app.ui.FillAbove
import com.wakit.app.ui.MenuButton
import com.wakit.app.ui.theme.Motion
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

private val LENGTHS = listOf(30, 60, 90)

/** The parts, how many there are, and how the video is cut. */
@Composable
internal fun PartsView(
    job: SplitJob,
    state: SplitState,
    actions: SplitActions,
    modifier: Modifier,
) {
    var asksLength by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the open dialog in here
    val least = if (LocalDensity.current.fontScale >= BIG_TEXT) Size.deckMinBigText else Size.deckMin
    FillAbove(least, modifier, { Deck(job, state, actions) }) {
        Column(Modifier.padding(top = Space.m), Arrangement.spacedBy(Space.m)) {
            // While it works, the buttons below say how far it is, and the deck gets the room
            if (!state.isBusy) {
                Count(job)
                if (state.hasVideo) {
                    Choices(job, actions) { asksLength = true }
                } else {
                    Text(
                        stringResource(R.string.only_parts_left),
                        Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
    if (asksLength) {
        LengthDialog((job.partMs / 1_000).toInt(), {
            asksLength = false
            actions.onLength(it * 1_000L)
        }) { asksLength = false }
    }
}

/** The result of the choices below, so it comes first. A new number rolls in. */
@Composable
private fun Count(job: SplitJob) =
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedContent(
            job.parts.size,
            transitionSpec = {
                val way = if (targetState > initialState) 1 else -1
                (slideInVertically(Motion.touch()) { it * way } + fadeIn()) togetherWith
                    (slideOutVertically(Motion.touch()) { -it * way } + fadeOut())
            },
            label = "parts",
        ) { Text(pluralStringResource(R.plurals.parts, it, it), style = MaterialTheme.typography.headlineSmall) }
        Text(
            stringResource(
                R.string.video_facts,
                DateUtils.formatElapsedTime(job.video.durationMs / 1_000),
                minOf(job.video.size.width, job.video.size.height),
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }

@Composable
private fun Choices(
    job: SplitJob,
    actions: SplitActions,
    onOther: () -> Unit,
) = ChoiceCard {
    val seconds = (job.partMs / 1_000).toInt()
    Text(stringResource(R.string.part_length), style = MaterialTheme.typography.titleMedium)
    val isOther = seconds !in LENGTHS
    val other = if (isOther) stringResource(R.string.seconds, seconds) else stringResource(R.string.other_length)
    Chips(
        LENGTHS.map {
            Chip(stringResource(R.string.seconds, it), it == seconds) { actions.onLength(it * 1_000L) }
        } + Chip(other, isOther, onClick = onOther),
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        val name = stringResource(R.string.quality)
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        MenuButton(name, Quality.entries.map { it to stringResource(it.label) }, job.quality, actions.onQuality)
    }
}

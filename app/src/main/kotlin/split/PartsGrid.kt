package com.wakit.app.split

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.wakit.app.R
import com.wakit.app.ui.Badge
import com.wakit.app.ui.CheckMark
import com.wakit.app.ui.Chip
import com.wakit.app.ui.Chips
import com.wakit.app.ui.ChoiceCard
import com.wakit.app.ui.MenuButton
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

private val LENGTHS = listOf(30, 60, 90)

/** Parts of a standing video are a little higher, so a face is not cut. */
private const val SLIMMEST_PART = 0.75f

/** The video, how it is cut, and all of its parts. */
@Composable
fun PartsGrid(
    job: SplitJob,
    state: SplitState,
    actions: SplitActions,
    modifier: Modifier = Modifier,
) {
    var asksLength by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the open dialog in here
    LazyVerticalGrid(
        GridCells.Adaptive(Size.part),
        modifier,
        verticalArrangement = Arrangement.spacedBy(Space.m),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { VideoCard(job, actions) }
        if (!state.isBusy) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Choices(job, actions) { asksLength = true }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                pluralStringResource(R.plurals.parts, job.parts.size, job.parts.size),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        items(job.parts, key = { it.number }) { PartCard(job, it, it.number in state.done, actions) }
    }
    if (asksLength) {
        LengthDialog((job.partMs / 1_000).toInt(), {
            asksLength = false
            actions.onLength(it * 1_000L)
        }) { asksLength = false }
    }
}

/** The video that is open, and the way to another one. */
@Composable
private fun VideoCard(
    job: SplitJob,
    actions: SplitActions,
) = ChoiceCard {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.l), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.sizeIn(maxWidth = Size.preview, maxHeight = Size.preview).aspectRatio(job.video.shape)) {
            Frame(job, 0, actions, ContentScale.Crop)
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(Space.xs)) {
            Text(DateUtils.formatElapsedTime(job.video.durationMs / 1_000), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.video_size, minOf(job.video.size.width, job.video.size.height)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    SideButton(R.drawable.ic_video_library, stringResource(R.string.choose_another), actions.onChoose)
}

private val Video.shape get() = size.width.toFloat() / size.height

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

@Composable
private fun PartCard(
    job: SplitJob,
    part: Part,
    isDone: Boolean,
    actions: SplitActions,
) {
    val length = DateUtils.formatElapsedTime(part.lengthMs / 1_000)
    val name = stringResource(R.string.part_name, part.number, length)
    val spoken = if (isDone) "$name, ${stringResource(R.string.part_ready)}" else name
    Box(
        Modifier.aspectRatio(job.video.shape.coerceIn(SLIMMEST_PART, 1f)).clearAndSetSemantics {
            contentDescription =
                spoken
        },
    ) {
        Frame(job, part.startMs, actions, ContentScale.Crop)
        Badge(length, Modifier.align(Alignment.BottomEnd))
        if (isDone) {
            CheckMark(Modifier.align(Alignment.TopEnd))
        }
    }
}

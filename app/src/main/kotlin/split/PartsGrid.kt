package com.wakit.app.split

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.wakit.app.R
import com.wakit.app.ui.AppChip
import com.wakit.app.ui.Badge
import com.wakit.app.ui.CheckMark
import com.wakit.app.ui.MenuButton
import com.wakit.app.ui.QuietButton
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

private val LENGTHS = listOf(30, 60, 90)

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
        verticalArrangement = Arrangement.spacedBy(Space.s),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { Preview(job, actions) }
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

@Composable
private fun Preview(
    job: SplitJob,
    actions: SplitActions,
) {
    val height = if (LocalWindowInfo.current.containerDpSize.height < Size.lowScreen) Size.previewLow else Size.preview
    val shape = job.video.size.let { it.width.toFloat() / it.height }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.heightIn(max = height).aspectRatio(shape)) {
            Frame(job, 0, actions, ContentScale.Fit)
            Badge(DateUtils.formatElapsedTime(job.video.durationMs / 1_000), Modifier.align(Alignment.BottomEnd))
        }
        QuietButton(stringResource(R.string.choose_another), actions.onChoose, R.drawable.ic_video_library)
    }
}

@Composable
private fun Choices(
    job: SplitJob,
    actions: SplitActions,
    onOther: () -> Unit,
) = Column {
    val seconds = (job.partMs / 1_000).toInt()
    Text(stringResource(R.string.part_length), style = MaterialTheme.typography.titleMedium)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        LENGTHS.forEach {
            AppChip(
                stringResource(R.string.seconds, it),
                it == seconds,
                { actions.onLength(it * 1_000L) },
            )
        }
        val other = seconds !in LENGTHS
        val name = if (other) stringResource(R.string.seconds, seconds) else stringResource(R.string.other_length)
        AppChip(name, other, onOther)
    }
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
    Box(Modifier.aspectRatio(1f).clearAndSetSemantics { contentDescription = spoken }) {
        Frame(job, part.startMs, actions, ContentScale.Crop)
        Badge(length, Modifier.align(Alignment.BottomEnd))
        if (isDone) {
            CheckMark(Modifier.align(Alignment.TopEnd))
        }
    }
}

package com.wakit.app.split

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.wakit.app.R
import com.wakit.app.settings.QualityDialog
import com.wakit.app.ui.AppChip
import com.wakit.app.ui.QuietButton
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

private val LENGTHS = listOf(30, 60, 90)

private enum class Asking { LENGTH, QUALITY }

/** The video, how it is cut, and all of its parts. */
@Composable
fun PartsGrid(
    job: SplitJob,
    state: SplitState,
    actions: SplitActions,
    modifier: Modifier = Modifier,
) {
    var asking by rememberSaveable { mutableStateOf<Asking?>(null) } // why: Compose keeps what is open in here
    LazyVerticalGrid(
        GridCells.Adaptive(Size.part),
        modifier,
        verticalArrangement = Arrangement.spacedBy(Space.s),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { Preview(job, actions) }
        if (!state.isBusy) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Choices(job, { actions.onLength(it * 1_000L) }) { asking = it }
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
    when (asking) {
        Asking.LENGTH ->
            LengthDialog((job.partMs / 1_000).toInt(), {
                asking = null
                actions.onLength(it * 1_000L)
            }) { asking = null }
        Asking.QUALITY ->
            QualityDialog(job.quality, {
                asking = null
                actions.onQuality(it)
            }) { asking = null }
        null -> Unit
    }
}

@Composable
private fun Preview(
    job: SplitJob,
    actions: SplitActions,
) {
    val height = if (LocalWindowInfo.current.containerDpSize.height < Size.lowScreen) Size.previewLow else Size.preview
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(height)) {
            Frame(job, 0, actions, ContentScale.Fit)
            Time(job.video.durationMs, Modifier.align(Alignment.BottomEnd))
        }
        QuietButton(stringResource(R.string.choose_another), actions.onChoose)
    }
}

@Composable
private fun Choices(
    job: SplitJob,
    onLength: (Int) -> Unit,
    onAsk: (Asking) -> Unit,
) = Column {
    val seconds = (job.partMs / 1_000).toInt()
    Text(stringResource(R.string.part_length), style = MaterialTheme.typography.titleMedium)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        LENGTHS.forEach { AppChip(stringResource(R.string.seconds, it), it == seconds, { onLength(it) }) }
        val other = seconds !in LENGTHS
        val name = if (other) stringResource(R.string.seconds, seconds) else stringResource(R.string.other_length)
        AppChip(name, other, { onAsk(Asking.LENGTH) })
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.quality), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        QuietButton(stringResource(job.quality.label), { onAsk(Asking.QUALITY) })
    }
}

@Composable
private fun PartCard(
    job: SplitJob,
    part: Part,
    isDone: Boolean,
    actions: SplitActions,
) {
    val name = stringResource(R.string.part_name, part.number, DateUtils.formatElapsedTime(part.lengthMs / 1_000))
    val spoken = if (isDone) "$name, ${stringResource(R.string.part_ready)}" else name
    Box(Modifier.aspectRatio(1f).clearAndSetSemantics { contentDescription = spoken }) {
        Frame(job, part.startMs, actions, ContentScale.Crop)
        Time(part.lengthMs, Modifier.align(Alignment.BottomEnd))
        if (isDone) {
            Icon(
                painterResource(R.drawable.ic_check),
                null,
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(Space.xs)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(Corner.small)),
                MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

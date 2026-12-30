package com.wakit.app.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.split.SplitState
import com.wakit.app.split.Work
import com.wakit.app.split.messageFor

/** What the last video does now, and what a press on it does. */
@Composable
internal fun StageWords(state: HomeState) {
    val title =
        when {
            state.isOpening -> stringResource(R.string.opening_video)
            state.last.job == null -> stringResource(R.string.split_video_about)
            else -> titleFor(state.last, state.last.job.parts.size)
        }
    if (state.isOpening || state.last.job == null) {
        return Text(title, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(aboutFor(state.last), style = MaterialTheme.typography.bodyLarge)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), null)
    }
}

@Composable
private fun titleFor(
    last: SplitState,
    total: Int,
) = when (val work = last.work) {
    is Work.Making -> stringResource(R.string.part_of, work.part, total)
    Work.Saving -> stringResource(R.string.saving)
    else ->
        if (last.isFresh) {
            pluralStringResource(R.plurals.parts_are_ready, total, total)
        } else {
            stringResource(R.string.last_video)
        }
}

@Composable
private fun aboutFor(last: SplitState): String {
    val work = last.work
    return when {
        last.isBusy -> stringResource(R.string.can_leave)
        work is Work.Stopped -> messageFor(work.problem, work.missingBytes)
        last.isFresh && last.hasVideo -> stringResource(R.string.change_length)
        last.isReady -> stringResource(R.string.last_video_ready)
        else -> stringResource(R.string.last_video_not_ready)
    }
}

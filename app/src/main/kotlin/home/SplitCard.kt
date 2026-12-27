package com.wakit.app.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.split.SplitState
import com.wakit.app.ui.IconBadge
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

private const val FILM_PARTS = 4
private const val FILM_ALPHA = 0.35f
private const val STRIP_ALPHA = 0.18f

/** The main tool. Its strip at the bottom is the last video, or a film when there is none. */
@Composable
internal fun SplitCard(
    last: SplitState,
    onSplit: () -> Unit,
    onLast: () -> Unit,
) = Surface(
    onSplit,
    Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(Corner.card),
    color = MaterialTheme.colorScheme.primary,
) {
    Column {
        Row(
            Modifier.heightIn(min = Size.bigCard).padding(Space.l),
            Arrangement.spacedBy(Space.l),
            Alignment.CenterVertically,
        ) {
            val color = LocalContentColor.current
            IconBadge(R.drawable.ic_content_cut, color.copy(alpha = STRIP_ALPHA), color, Size.thumb)
            Column {
                Text(stringResource(R.string.split_video), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.split_video_about), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (last.job == null) Film() else LastVideo(last, onLast)
    }
}

/** One line for each part, as above a status in WhatsApp. */
@Composable
private fun Film() =
    Row(Modifier.fillMaxWidth().padding(Space.l, Space.none, Space.l, Space.l), Arrangement.spacedBy(Space.xs)) {
        val color = LocalContentColor.current
        repeat(FILM_PARTS) { part ->
            val shown = if (part == 0) color else color.copy(alpha = FILM_ALPHA)
            Box(Modifier.weight(1f).height(Size.film).background(shown, CircleShape))
        }
    }

/** The last video, inside the card that split it. The card itself starts a new one. */
@Composable
private fun LastVideo(
    last: SplitState,
    onClick: () -> Unit,
) {
    val color = LocalContentColor.current
    val status =
        when {
            last.isBusy -> R.string.preparing
            last.isReady -> R.string.last_video_ready
            else -> R.string.last_video_not_ready
        }
    Surface(
        onClick,
        Modifier.fillMaxWidth().padding(Space.m, Space.none, Space.m, Space.m),
        shape = RoundedCornerShape(Corner.control),
        color = color.copy(alpha = STRIP_ALPHA),
        contentColor = color,
    ) {
        Column(Modifier.padding(Space.m), Arrangement.spacedBy(Space.s)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_movie), null)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.last_video), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(status), style = MaterialTheme.typography.bodyMedium)
                }
                Icon(painterResource(R.drawable.ic_chevron_right), null)
            }
            if (last.isBusy) {
                LinearProgressIndicator(
                    { last.progress },
                    Modifier.fillMaxWidth(),
                    color,
                    color.copy(alpha = FILM_ALPHA),
                )
            }
        }
    }
}

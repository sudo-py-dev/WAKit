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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.Page
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

private const val FILM_PARTS = 4
private const val FILM_ALPHA = 0.35f

@Composable
fun HomeScreen(
    last: SplitState,
    onSplit: () -> Unit,
    onLast: () -> Unit,
    onSettings: () -> Unit,
) = Page(
    stringResource(R.string.app_name),
    action = { IconAction(R.drawable.ic_settings, stringResource(R.string.settings), onSettings) },
) { modifier ->
    Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
        SplitCard(onSplit)
        if (last.job != null) LastVideo(last, onLast)
    }
}

@Composable
private fun SplitCard(onClick: () -> Unit) =
    Surface(
        onClick,
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Corner.card),
        color = MaterialTheme.colorScheme.primary,
    ) {
        Column {
            Row(
                Modifier.heightIn(min = Size.bigButton).padding(Space.l),
                Arrangement.spacedBy(Space.l),
                Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_content_cut), null, Modifier.size(Size.iconBig))
                Column {
                    Text(stringResource(R.string.split_video), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.split_video_about), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(Modifier.fillMaxWidth().height(Size.film), Arrangement.spacedBy(Space.xs)) {
                repeat(FILM_PARTS) {
                    Box(
                        Modifier
                            .weight(
                                1f,
                            ).height(Size.film)
                            .background(LocalContentColor.current.copy(alpha = FILM_ALPHA)),
                    )
                }
            }
        }
    }

@Composable
private fun LastVideo(
    last: SplitState,
    onClick: () -> Unit,
) = Surface(
    onClick,
    Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(Corner.card),
    color = MaterialTheme.colorScheme.surfaceContainer,
) {
    Column(Modifier.padding(Space.l), Arrangement.spacedBy(Space.s)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.l), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_movie), null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.last_video), style = MaterialTheme.typography.titleMedium)
                val status =
                    when {
                        last.isBusy -> R.string.preparing
                        last.isReady -> R.string.last_video_ready
                        else -> R.string.last_video_not_ready
                    }
                Text(stringResource(status), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(painterResource(R.drawable.ic_chevron_right), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (last.isBusy) LinearProgressIndicator({ last.progress }, Modifier.fillMaxWidth())
    }
}

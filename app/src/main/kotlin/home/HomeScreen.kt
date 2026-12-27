package com.wakit.app.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.split.SplitState
import com.wakit.app.ui.BIG_TEXT
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.Page
import com.wakit.app.ui.RowCard
import com.wakit.app.ui.SmallCard
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

private const val FILM_PARTS = 4
private const val FILM_ALPHA = 0.35f

class HomeActions(
    val onSplit: () -> Unit = {},
    val onLast: () -> Unit = {},
    val onStatuses: () -> Unit = {},
    val onCleanUp: () -> Unit = {},
    val onChat: () -> Unit = {},
    val onSettings: () -> Unit = {},
)

@Composable
fun HomeScreen(
    last: SplitState,
    actions: HomeActions,
) = Page(
    stringResource(R.string.app_name),
    action = { IconAction(R.drawable.ic_settings, stringResource(R.string.settings), actions.onSettings) },
) { modifier ->
    Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
        val colors = MaterialTheme.colorScheme
        BigCard(
            R.drawable.ic_content_cut,
            stringResource(R.string.split_video),
            stringResource(R.string.split_video_about),
            colors.primary,
            actions.onSplit,
        ) { Film() }
        if (last.job != null) LastVideo(last, actions.onLast)
        BigCard(
            R.drawable.ic_photo_library,
            stringResource(R.string.status_saver),
            stringResource(R.string.status_saver_about),
            colors.secondaryContainer,
            actions.onStatuses,
        )
        RowCard(
            R.drawable.ic_cleaning_services,
            stringResource(R.string.clean_up),
            stringResource(R.string.clean_up_about),
            actions.onCleanUp,
        )
        SmallTools(
            listOf(
                SmallTool(R.drawable.ic_chat, R.string.open_chat, R.string.open_chat_about, actions.onChat),
            ),
        )
    }
}

private class SmallTool(
    @param:DrawableRes val icon: Int,
    @param:StringRes val title: Int,
    @param:StringRes val about: Int,
    val onClick: () -> Unit,
)

/** Two beside each other, as high as the higher one. Big text gets a whole row for each. */
@Composable
private fun SmallTools(tools: List<SmallTool>) =
    tools.chunked(if (LocalDensity.current.fontScale >= BIG_TEXT) 1 else 2).forEach { pair ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(Space.m)) {
            pair.forEach { tool ->
                val modifier = Modifier.weight(1f).fillMaxHeight()
                SmallCard(tool.icon, stringResource(tool.title), stringResource(tool.about), modifier, tool.onClick)
            }
        }
    }

@Composable
private fun BigCard(
    @DrawableRes icon: Int,
    title: String,
    about: String,
    color: Color,
    onClick: () -> Unit,
    edge: @Composable () -> Unit = {},
) = Surface(onClick, Modifier.fillMaxWidth(), shape = RoundedCornerShape(Corner.card), color = color) {
    Column {
        Row(
            Modifier.heightIn(min = Size.bigButton).padding(Space.l),
            Arrangement.spacedBy(Space.l),
            Alignment.CenterVertically,
        ) {
            Icon(painterResource(icon), null, Modifier.size(Size.iconBig))
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(about, style = MaterialTheme.typography.bodyMedium)
            }
        }
        edge()
    }
}

@Composable
private fun Film() =
    Row(Modifier.fillMaxWidth().height(Size.film), Arrangement.spacedBy(Space.xs)) {
        val color = LocalContentColor.current.copy(alpha = FILM_ALPHA)
        repeat(FILM_PARTS) { Box(Modifier.weight(1f).height(Size.film).background(color)) }
    }

@Composable
private fun LastVideo(
    last: SplitState,
    onClick: () -> Unit,
) {
    val status =
        when {
            last.isBusy -> R.string.preparing
            last.isReady -> R.string.last_video_ready
            else -> R.string.last_video_not_ready
        }
    RowCard(R.drawable.ic_movie, stringResource(R.string.last_video), stringResource(status), onClick) {
        if (last.isBusy) LinearProgressIndicator({ last.progress }, Modifier.fillMaxWidth())
    }
}

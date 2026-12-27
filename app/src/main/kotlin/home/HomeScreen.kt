package com.wakit.app.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.Screen
import com.wakit.app.extraTools
import com.wakit.app.split.SplitState
import com.wakit.app.ui.Beside
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.IconBadge
import com.wakit.app.ui.Page
import com.wakit.app.ui.RowCard
import com.wakit.app.ui.SmallCard
import com.wakit.app.ui.atEdge
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

private const val FILM_PARTS = 4
private const val FILM_ALPHA = 0.35f
private const val BADGE_ALPHA = 0.18f

class HomeActions(
    val onSplit: () -> Unit = {},
    val onLast: () -> Unit = {},
    val onOpen: (Screen) -> Unit = {},
)

@Composable
fun HomeScreen(
    last: SplitState,
    actions: HomeActions,
    notice: @Composable () -> Unit = {},
) = Page(
    stringResource(R.string.app_name),
    action = {
        IconAction(R.drawable.ic_settings, stringResource(R.string.settings), Modifier.atEdge(end = true)) {
            actions.onOpen(Screen.SETTINGS)
        }
    },
) { modifier ->
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.l),
        Arrangement.spacedBy(Space.m),
    ) {
        notice()
        val colors = MaterialTheme.colorScheme
        BigCard(
            R.drawable.ic_content_cut,
            stringResource(R.string.split_video),
            stringResource(R.string.split_video_about),
            colors.primary,
            colors.onPrimary.copy(alpha = BADGE_ALPHA),
            actions.onSplit,
        ) { Film() }
        if (last.job != null) LastVideo(last, actions.onLast)
        BigCard(
            R.drawable.ic_photo_library,
            stringResource(R.string.status_saver),
            stringResource(R.string.status_saver_about),
            colors.secondaryContainer,
            colors.surfaceContainer,
            { actions.onOpen(Screen.STATUS) },
        )
        RowCard(
            R.drawable.ic_cleaning_services,
            stringResource(R.string.clean_up),
            stringResource(R.string.clean_up_about),
            { actions.onOpen(Screen.CLEAN) },
            tone = Tone.AMBER,
        )
        Beside(
            {
                SmallCard(
                    R.drawable.ic_chat,
                    stringResource(R.string.open_chat),
                    stringResource(R.string.open_chat_about),
                    Tone.TEAL,
                    it,
                ) {
                    actions.onOpen(Screen.CHAT)
                }
            },
            {
                SmallCard(
                    R.drawable.ic_fit_screen,
                    stringResource(R.string.fit_photo),
                    stringResource(R.string.fit_photo_about),
                    Tone.VIOLET,
                    it,
                ) {
                    actions.onOpen(Screen.FIT)
                }
            },
        )
        Beside(
            {
                SmallCard(
                    R.drawable.ic_sticky_note_2,
                    stringResource(R.string.stickers),
                    stringResource(R.string.stickers_about),
                    Tone.ROSE,
                    it,
                ) {
                    actions.onOpen(Screen.STICKERS)
                }
            },
            *extraTools
                .map<_, @Composable (Modifier) -> Unit> { tool -> { tool(it) { actions.onOpen(Screen.EXTRA) } } }
                .toTypedArray(),
        )
    }
}

@Composable
private fun BigCard(
    @DrawableRes icon: Int,
    title: String,
    about: String,
    color: Color,
    badge: Color,
    onClick: () -> Unit,
    edge: @Composable () -> Unit = {},
) = Surface(onClick, Modifier.fillMaxWidth(), shape = RoundedCornerShape(Corner.card), color = color) {
    Column {
        Row(
            Modifier.heightIn(min = Size.bigCard).padding(Space.l),
            Arrangement.spacedBy(Space.l),
            Alignment.CenterVertically,
        ) {
            IconBadge(icon, badge, LocalContentColor.current, Size.thumb)
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(about, style = MaterialTheme.typography.bodyMedium)
            }
        }
        edge()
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

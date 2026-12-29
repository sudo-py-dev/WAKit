package com.wakit.app.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.Screen
import com.wakit.app.extraTools
import com.wakit.app.split.SplitState
import com.wakit.app.ui.Beside
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.Page
import com.wakit.app.ui.RowCard
import com.wakit.app.ui.SmallCard
import com.wakit.app.ui.atEdge
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

class HomeActions(
    val onSplit: () -> Unit = {},
    val onLast: () -> Unit = {},
    val onOpen: (Screen) -> Unit = {},
)

@Composable
fun HomeScreen(
    last: SplitState,
    actions: HomeActions,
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
        SplitCard(last, actions.onSplit, actions.onLast)
        RowCard(
            R.drawable.ic_photo_library,
            stringResource(R.string.status_saver),
            stringResource(R.string.status_saver_about),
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
            {
                SmallCard(
                    R.drawable.ic_swap_horiz,
                    stringResource(R.string.telegram_stickers),
                    stringResource(R.string.telegram_stickers_about),
                    Tone.TEAL,
                    it,
                ) {
                    actions.onOpen(Screen.TELEGRAM)
                }
            },
        )
        Beside(
            *extraTools
                .map<_, @Composable (Modifier) -> Unit> { tool -> { tool(it) { actions.onOpen(Screen.EXTRA) } } }
                .toTypedArray(),
        )
    }
}

package com.wakit.app.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.Screen
import com.wakit.app.clean.WhatsAppFile
import com.wakit.app.extraTools
import com.wakit.app.split.SplitActions
import com.wakit.app.split.SplitState
import com.wakit.app.status.Status
import com.wakit.app.ui.BIG_TEXT
import com.wakit.app.ui.Beside
import com.wakit.app.ui.FillAbove
import com.wakit.app.ui.ToolButton
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

class HomeActions(
    val onSplit: () -> Unit = {},
    val onLast: () -> Unit = {},
    val onOpen: (Screen) -> Unit = {},
    val split: SplitActions = SplitActions(),
    val picture: suspend (Status) -> ImageBitmap? = { null },
)

/** What the first screen knows. [files] are from the last look of Clean up. */
class HomeState(
    val last: SplitState = SplitState(),
    val statuses: List<Status> = emptyList(),
    val files: List<WhatsAppFile> = emptyList(),
    val hasWhatsApp: Boolean = true,
    val isOpening: Boolean = false,
)

@Composable
fun HomeScreen(
    state: HomeState,
    actions: HomeActions,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val safe = WindowInsets.safeDrawing
    if (maxWidth > maxHeight && LocalDensity.current.fontScale < BIG_TEXT) {
        Row {
            val shape = RoundedCornerShape(topEnd = Corner.stage, bottomEnd = Corner.stage)
            Box(Modifier.weight(1f).fillMaxHeight(), propagateMinConstraints = true) {
                HomeStage(
                    state,
                    actions,
                    shape,
                    safe.only(WindowInsetsSides.Top + WindowInsetsSides.Start),
                    safe.only(WindowInsetsSides.Bottom + WindowInsetsSides.Start),
                    isLow = true,
                )
            }
            val sides = WindowInsetsSides.Vertical + WindowInsetsSides.End
            Tools(
                state,
                actions,
                Modifier.weight(1f).verticalScroll(rememberScrollState()).windowInsetsPadding(safe.only(sides)),
            )
        }
    } else {
        val least = if (state.last.shape == StageShape.WHOLE) Size.stageMin else Size.stageParts
        FillAbove(least, Modifier.fillMaxSize(), {
            val sides = WindowInsetsSides.Top + WindowInsetsSides.Horizontal
            HomeStage(
                state,
                actions,
                RoundedCornerShape(bottomStart = Corner.stage, bottomEnd = Corner.stage),
                safe.only(sides),
                safe.only(WindowInsetsSides.Horizontal),
            )
        }) {
            Box(Modifier.fillMaxWidth(), Alignment.TopCenter) {
                val sides = WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                Tools(
                    state,
                    actions,
                    Modifier.windowInsetsPadding(safe.only(sides)).widthIn(max = Size.contentMax).fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun Tools(
    state: HomeState,
    actions: HomeActions,
    modifier: Modifier,
) = Column(modifier.padding(Space.l), Arrangement.spacedBy(Space.m)) {
    Beside(
        { StatusCard(state.statuses, actions, it) { actions.onOpen(Screen.STATUS) } },
        { SpaceOverview(state.files, it) { actions.onOpen(Screen.CLEAN) } },
    )
    Surface(shape = RoundedCornerShape(Corner.card), color = MaterialTheme.colorScheme.surfaceContainer) {
        SmallTools(actions.onOpen)
    }
}

@Composable
private fun SmallTools(onOpen: (Screen) -> Unit) {
    val tools =
        listOf<@Composable (Modifier) -> Unit>(
            {
                ToolButton(
                    R.drawable.ic_chat,
                    stringResource(R.string.open_chat),
                    stringResource(R.string.open_chat_about),
                    Tone.TEAL,
                    it,
                ) { onOpen(Screen.CHAT) }
            },
            {
                ToolButton(
                    R.drawable.ic_fit_screen,
                    stringResource(R.string.fit_photo),
                    stringResource(R.string.fit_photo_about),
                    Tone.VIOLET,
                    it,
                ) { onOpen(Screen.FIT) }
            },
            {
                ToolButton(
                    R.drawable.ic_sticky_note_2,
                    stringResource(R.string.stickers),
                    stringResource(R.string.stickers_about),
                    Tone.ROSE,
                    it,
                ) { onOpen(Screen.STICKERS) }
            },
        ) + extraTools.map { tool -> { modifier -> tool(modifier) { onOpen(Screen.EXTRA) } } }
    if (LocalDensity.current.fontScale >= BIG_TEXT) {
        Column { tools.forEach { it(Modifier) } }
    } else {
        Row(Modifier.fillMaxWidth()) { tools.forEach { it(Modifier.weight(1f)) } }
    }
}

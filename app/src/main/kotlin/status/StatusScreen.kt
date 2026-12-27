package com.wakit.app.status

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.folder.AppSwitch
import com.wakit.app.folder.BeforeFiles
import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp
import com.wakit.app.ui.Chip
import com.wakit.app.ui.Chips
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Message
import com.wakit.app.ui.Page
import com.wakit.app.ui.PictureTile
import com.wakit.app.ui.Segments
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.atEdge
import com.wakit.app.ui.rememberFeel
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

class StatusActions(
    val onBack: () -> Unit = {},
    val onOpenFolder: () -> Unit = {},
    val onApp: (WhatsApp) -> Unit = {},
    val onShowSaved: (Boolean) -> Unit = {},
    val onFilter: (Filter) -> Unit = {},
    val onToggle: (Status) -> Unit = {},
    val onChooseAll: () -> Unit = {},
    val onChooseNone: () -> Unit = {},
    val onSave: (List<Status>) -> Unit = {},
    val onShare: (List<Status>) -> Unit = {},
    val onBroken: () -> Unit = {},
    val onPostAgain: (Status) -> Unit = {},
    val picture: suspend (Status, isBig: Boolean) -> ImageBitmap? = { _, _ -> null },
)

@Composable
fun StatusScreen(
    state: StatusState,
    installed: List<WhatsApp>,
    actions: StatusActions,
) {
    var open by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps the open status in here
    val title = stringResource(R.string.status_saver)
    val switch = @Composable { AppSwitch(state.app, installed, actions.onApp) }
    when {
        state.stage != Stage.READY -> BeforeFiles(title, state.stage, actions.onBack, actions.onOpenFolder, switch)
        state.shown.any { it.link == open } ->
            StatusViewer(state.shown, open.orEmpty(), state.isSaving, actions, { open = it }) { open = null }
        else -> StatusList(state, title, switch, actions) { open = it.link }
    }
}

@Composable
private fun StatusList(
    state: StatusState,
    title: String,
    switch: @Composable () -> Unit,
    actions: StatusActions,
    onOpen: (Status) -> Unit,
) {
    val isChoosing = state.chosen.isNotEmpty()
    BackHandler(isChoosing, actions.onChooseNone)
    Page(
        if (isChoosing) pluralStringResource(R.plurals.chosen, state.chosen.size, state.chosen.size) else title,
        onBack = if (isChoosing) actions.onChooseNone else actions.onBack,
        isChoosing = isChoosing,
        action = {
            if (isChoosing) {
                IconAction(
                    R.drawable.ic_select_all,
                    stringResource(R.string.choose_all),
                    Modifier.atEdge(end = true),
                    actions.onChooseAll,
                )
            } else {
                switch()
            }
        },
        bottom = if (isChoosing) ({ ChosenButtons(state, actions) }) else null,
    ) { modifier ->
        Column(modifier, Arrangement.spacedBy(Space.s)) {
            Choices(state, actions)
            when {
                state.shown.isNotEmpty() -> StatusGrid(state, actions, onOpen)
                state.showsSaved ->
                    Message(
                        R.drawable.ic_photo_library,
                        stringResource(R.string.statuses_none_saved),
                        Modifier.fillMaxSize(),
                    )
                else ->
                    Message(
                        R.drawable.ic_photo_library,
                        stringResource(R.string.statuses_none),
                        Modifier.fillMaxSize(),
                    )
            }
        }
    }
}

@Composable
private fun Choices(
    state: StatusState,
    actions: StatusActions,
) = Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
    val views = listOf(false to stringResource(R.string.statuses_new), true to stringResource(R.string.statuses_saved))
    Segments(views, state.showsSaved, actions.onShowSaved)
    Chips(
        listOf(
            Chip(stringResource(R.string.all), state.filter == Filter.ALL) { actions.onFilter(Filter.ALL) },
            Chip(stringResource(R.string.photos), state.filter == Filter.PHOTOS, R.drawable.ic_image) {
                actions.onFilter(Filter.PHOTOS)
            },
            Chip(stringResource(R.string.videos), state.filter == Filter.VIDEOS, R.drawable.ic_movie) {
                actions.onFilter(Filter.VIDEOS)
            },
        ),
    )
    if (state.shown.isNotEmpty()) {
        Text(stringResource(R.string.statuses_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StatusGrid(
    state: StatusState,
    actions: StatusActions,
    onOpen: (Status) -> Unit,
) = LazyVerticalGrid(
    GridCells.Adaptive(Size.tile),
    Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(Space.s),
    horizontalArrangement = Arrangement.spacedBy(Space.s),
) {
    items(state.shown, key = { it.link }) { status ->
        val feel = rememberFeel()
        val isChosen = status.link in state.chosen
        val kind = stringResource(if (status.isVideo) R.string.video else R.string.photo)
        val saved = stringResource(R.string.saved)
        val isMarked = status.isSaved && !state.showsSaved
        PictureTile(
            spoken = if (isMarked) "$kind, $saved" else kind,
            icon = if (status.isVideo) R.drawable.ic_movie else R.drawable.ic_image,
            isChosen = isChosen,
            onClick = {
                if (state.chosen.isEmpty()) {
                    onOpen(status)
                } else {
                    feel.turned(!isChosen)
                    actions.onToggle(status)
                }
            },
            onHold = { actions.onToggle(status) },
            holdName = stringResource(R.string.choose),
            badge = if (isMarked) saved else null,
            isVideo = status.isVideo,
            key = status.link,
        ) { actions.picture(status, false) }
    }
}

@Composable
private fun ChosenButtons(
    state: StatusState,
    actions: StatusActions,
) {
    val chosen = state.shown.filter { it.link in state.chosen }
    val share = stringResource(R.string.share)
    if (state.showsSaved) {
        MainButton(R.drawable.ic_share, share, { actions.onShare(chosen) })
    } else {
        val name = pluralStringResource(R.plurals.save_count, chosen.size, chosen.size)
        MainButton(R.drawable.ic_download, name, { actions.onSave(chosen) }, enabled = !state.isSaving)
        SideButton(R.drawable.ic_share, share, { actions.onShare(chosen) })
    }
}

package com.wakit.app.status

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.folder.AppSwitch
import com.wakit.app.folder.BeforeFiles
import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp
import com.wakit.app.ui.AppChip
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Message
import com.wakit.app.ui.Page
import com.wakit.app.ui.PictureTile
import com.wakit.app.ui.QuietButton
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
                IconAction(R.drawable.ic_select_all, stringResource(R.string.choose_all), actions.onChooseAll)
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
) = Column {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        AppChip(
            stringResource(R.string.statuses_new),
            !state.showsSaved,
            { actions.onShowSaved(false) },
            Modifier.weight(1f),
        )
        AppChip(
            stringResource(R.string.statuses_saved),
            state.showsSaved,
            { actions.onShowSaved(true) },
            Modifier.weight(1f),
        )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        AppChip(stringResource(R.string.all), state.filter == Filter.ALL, { actions.onFilter(Filter.ALL) })
        AppChip(stringResource(R.string.photos), state.filter == Filter.PHOTOS, { actions.onFilter(Filter.PHOTOS) })
        AppChip(stringResource(R.string.videos), state.filter == Filter.VIDEOS, { actions.onFilter(Filter.VIDEOS) })
    }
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
        val kind = stringResource(if (status.isVideo) R.string.video else R.string.photo)
        val saved = stringResource(R.string.saved)
        val isMarked = status.isSaved && !state.showsSaved
        PictureTile(
            spoken = if (isMarked) "$kind, $saved" else kind,
            icon = if (status.isVideo) R.drawable.ic_play_circle else R.drawable.ic_image,
            isChosen = status.link in state.chosen,
            onClick = { if (state.chosen.isEmpty()) onOpen(status) else actions.onToggle(status) },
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
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (state.showsSaved) {
            MainButton(stringResource(R.string.share), { actions.onShare(chosen) })
        } else {
            val name = pluralStringResource(R.plurals.save_count, chosen.size, chosen.size)
            MainButton(name, { actions.onSave(chosen) }, enabled = !state.isSaving)
            QuietButton(stringResource(R.string.share), { actions.onShare(chosen) })
        }
    }
}

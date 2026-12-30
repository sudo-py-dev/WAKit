package com.wakit.app.clean

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import com.wakit.app.R
import com.wakit.app.ui.BIG_TEXT
import com.wakit.app.ui.Beside
import com.wakit.app.ui.Centered
import com.wakit.app.ui.DeleteDialog
import com.wakit.app.ui.LateLoading
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Message
import com.wakit.app.ui.Page
import com.wakit.app.ui.ProgressLine
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import com.wakit.app.work.Steps

/** The files of one kind. Of files that are there twice, the oldest cannot be chosen here. */
@Composable
fun FilesScreen(
    shelf: Shelf,
    state: CleanState,
    actions: CleanActions,
    onClose: () -> Unit,
) {
    val files = remember(state.files, state.copies, state.junk, state.before, shelf) { state.on(shelf) }
    val free = remember(files) { if (shelf == Shelf.COPIES) state.extraCopies else files }
    val ids = remember(free) { free.map { it.id }.toSet() }
    val chosen = files.filter { it.id in state.chosen }
    var previewing by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps it
    var isAsking by rememberSaveable { mutableStateOf(false) } // why: the question stays open over the files
    val shown = files.firstOrNull { it.id == previewing }
    if (shown != null) {
        FilePreview(shown, actions, onClose = { previewing = null })
        return
    }
    // Big words over the buttons would leave no room for the files, so they are above the files then
    val isBigText = LocalDensity.current.fontScale >= BIG_TEXT
    ChoosePage(
        title = stringResource(shelf.title),
        chosen = chosen.size,
        actions = actions,
        onClose = onClose,
        bottom = {
            when {
                state.moving != null ->
                    MovingLine(state.moving, actions, if (state.isDeleting) R.string.deleting else R.string.moving)
                chosen.isNotEmpty() -> {
                    if (!isBigText) {
                        Text(
                            stringResource(R.string.gone_from_chat),
                            Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                    val count = pluralStringResource(R.plurals.delete_count, chosen.size, chosen.size)
                    Beside(
                        { SideButton(R.drawable.ic_delete_forever, count, { isAsking = true }, it) },
                        {
                            MainButton(
                                R.drawable.ic_delete,
                                stringResource(R.string.move_to_bin, size(chosen.sumOf { it.size })),
                                actions.onMoveToBin,
                                it,
                            )
                        },
                    )
                }
            }
        },
    ) { modifier ->
        when {
            shelf == Shelf.COPIES && state.copies == null ->
                Centered(modifier) { LateLoading(stringResource(R.string.comparing)) }
            files.isEmpty() -> Message(R.drawable.ic_check, stringResource(R.string.no_files), modifier)
            else -> {
                val hint =
                    when {
                        isBigText && chosen.isNotEmpty() -> R.string.gone_from_chat
                        shelf == Shelf.COPIES -> R.string.copies_hint
                        shelf == Shelf.STICKERS || shelf == Shelf.OLD_STICKERS -> R.string.sticker_files_hint
                        shelf.junk != null -> R.string.junk_hint
                        shelf.isPictures -> R.string.files_hint
                        else -> R.string.files_hint_list
                    }
                val kept = stringResource(R.string.kept)
                val note = @Composable { file: WhatsAppFile -> if (file.id in ids) null else kept }
                val onPreview: (WhatsAppFile) -> Unit = { previewing = it.id }
                if (shelf.isPictures) {
                    FileGrid(files, ids, stringResource(hint), state, actions, modifier, note, onPreview)
                } else {
                    FileList(files, ids, stringResource(hint), state, actions, modifier, note, onPreview)
                }
            }
        }
    }
    if (isAsking) {
        val ids = chosen.map { it.id }.toSet()
        DeleteDialog(
            pluralStringResource(R.plurals.delete_forever, ids.size, ids.size),
            stringResource(R.string.cannot_be_undone),
            {
                isAsking = false
                actions.onDeleteForever(ids)
            },
        ) { isAsking = false }
    }
}

@Composable
internal fun ChoosePage(
    title: String,
    chosen: Int,
    actions: CleanActions,
    onClose: () -> Unit,
    bottom: @Composable () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val isChoosing = chosen > 0
    val chooseNone = { actions.onChooseOnly(emptyList()) }
    BackHandler(isChoosing, chooseNone)
    Page(
        if (isChoosing) pluralStringResource(R.plurals.chosen, chosen, chosen) else title,
        onBack = if (isChoosing) chooseNone else onClose,
        isChoosing = isChoosing,
        bottom = bottom,
        content = content,
    )
}

/** Above the files: what to do here, and one press for [all] of them or none. Its box is over the boxes of the rows. */
@Composable
internal fun ChooseAll(
    hint: String,
    all: Set<String>,
    state: CleanState,
    actions: CleanActions,
) = Column {
    Text(hint, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val isAll = state.chosen.containsAll(all)
    val mark =
        when {
            isAll -> ToggleableState.On
            state.chosen.isEmpty() -> ToggleableState.Off
            else -> ToggleableState.Indeterminate
        }
    if (all.isNotEmpty()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Corner.picture))
                .triStateToggleable(mark, state.moving == null, Role.Checkbox) {
                    actions.onChooseOnly(if (isAll) emptySet() else all)
                }.heightIn(min = Size.touchMin)
                .padding(horizontal = Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.choose_all), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            TriStateCheckbox(mark, onClick = null, Modifier.padding(end = Space.s))
        }
    }
}

@Composable
internal fun MovingLine(
    steps: Steps,
    actions: CleanActions,
    @StringRes text: Int = R.string.moving,
) = ProgressLine(stringResource(text, steps.done, steps.total), steps, actions.onStopMoving)

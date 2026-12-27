package com.wakit.app.clean

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.wakit.app.R
import com.wakit.app.ui.Centered
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.LateLoading
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Message
import com.wakit.app.ui.Page
import com.wakit.app.ui.atEdge
import com.wakit.app.ui.theme.Space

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
    ChoosePage(
        title = stringResource(shelf.title),
        chosen = chosen.size,
        actions = actions,
        all = ids,
        onClose = onClose,
        bottom = {
            when {
                state.moving != null -> Progress(state.moving)
                chosen.isNotEmpty() -> {
                    Text(
                        stringResource(R.string.gone_from_chat),
                        Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    MainButton(
                        R.drawable.ic_delete,
                        stringResource(R.string.move_to_bin, size(chosen.sumOf { it.size })),
                        actions.onMoveToBin,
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
                        shelf == Shelf.COPIES -> R.string.copies_hint
                        shelf == Shelf.STICKERS || shelf == Shelf.OLD_STICKERS -> R.string.sticker_files_hint
                        shelf.junk != null -> R.string.junk_hint
                        else -> R.string.files_hint
                    }
                val kept = stringResource(R.string.kept)
                val note = @Composable { file: WhatsAppFile -> if (file.id in ids) null else kept }
                if (shelf.isPictures) {
                    FileGrid(files, stringResource(hint), state, actions, modifier, note)
                } else {
                    FileList(files, stringResource(hint), state, actions, modifier, { it.id in ids }, note)
                }
            }
        }
    }
}

@Composable
internal fun ChoosePage(
    title: String,
    chosen: Int,
    actions: CleanActions,
    all: Set<String>,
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
        action = {
            if (all.isNotEmpty()) {
                IconAction(R.drawable.ic_select_all, stringResource(R.string.choose_all), Modifier.atEdge(end = true)) {
                    actions.onChooseOnly(all)
                }
            }
        },
        bottom = bottom,
        content = content,
    )
}

@Composable
internal fun Progress(moving: Moving) = ProgressLine(stringResource(R.string.moving, moving.done, moving.total), moving)

@Composable
internal fun ProgressLine(
    text: String,
    moving: Moving,
) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.s), Alignment.CenterHorizontally) {
    Text(text)
    LinearProgressIndicator({ moving.done.toFloat() / moving.total }, Modifier.fillMaxWidth())
}

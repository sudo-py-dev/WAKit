package com.wakit.app.clean

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.ui.Beside
import com.wakit.app.ui.DeleteDialog
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Message
import com.wakit.app.ui.SideButton

/** What was moved away, for 7 days. Without a choice it can be emptied, and what is chosen is restored or deleted. */
@Composable
fun BinScreen(
    state: CleanState,
    actions: CleanActions,
    onClose: () -> Unit,
) {
    var isAsking by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the open dialog in here
    var previewing by rememberSaveable { mutableStateOf<String?>(null) } // why: Compose keeps the open file in here
    val shown = state.bin.firstOrNull { it.file.id == previewing }?.file
    if (shown != null) {
        FilePreview(shown, actions, onClose = { previewing = null })
        return
    }
    val now = remember(state.bin) { System.currentTimeMillis() }
    val days = remember(state.bin) { state.bin.associate { it.file.id to it.daysLeft(now).toInt() } }
    val chosen = days.keys.intersect(state.chosen)
    ChoosePage(
        title = stringResource(R.string.bin),
        chosen = chosen.size,
        actions = actions,
        onClose = onClose,
        bottom = {
            when {
                state.moving != null ->
                    MovingLine(state.moving, actions, if (state.isDeleting) R.string.deleting else R.string.moving)
                chosen.isNotEmpty() -> ChosenButtons(chosen.size, actions.onRestore) { isAsking = true }
                state.bin.isNotEmpty() ->
                    SideButton(R.drawable.ic_delete_forever, stringResource(R.string.empty_bin), { isAsking = true })
            }
        },
    ) { modifier ->
        if (state.bin.isEmpty()) {
            Message(R.drawable.ic_delete, stringResource(R.string.bin_empty), modifier)
        } else {
            BinList(state, days, actions, modifier) { previewing = it.id }
        }
    }
    if (isAsking) {
        val ids = chosen.ifEmpty { days.keys }
        val title = pluralStringResource(R.plurals.delete_forever, ids.size, ids.size)
        DeleteDialog(title, stringResource(R.string.cannot_be_undone), {
            isAsking = false
            actions.onDeleteForever(ids)
        }) { isAsking = false }
    }
}

@Composable
private fun ChosenButtons(
    count: Int,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
) {
    val delete = pluralStringResource(R.plurals.delete_count, count, count)
    val restore = pluralStringResource(R.plurals.restore_count, count, count)
    Beside(
        { SideButton(R.drawable.ic_delete_forever, delete, onDelete, it) },
        { MainButton(R.drawable.ic_restore_from_trash, restore, onRestore, it) },
    )
}

@Composable
private fun BinList(
    state: CleanState,
    days: Map<String, Int>,
    actions: CleanActions,
    modifier: Modifier,
    onPreview: (WhatsAppFile) -> Unit,
) = FileList(
    files = state.bin.sortedByDescending { it.file.changed }.map { it.file },
    all = days.keys,
    hint = stringResource(R.string.bin_hint),
    state = state,
    actions = actions,
    modifier = modifier,
    note = { file -> days[file.id]?.let { pluralStringResource(R.plurals.days_left, it, it) } },
    onPreview = onPreview,
)

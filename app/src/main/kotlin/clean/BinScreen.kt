package com.wakit.app.clean

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.ui.DeleteDialog
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Message
import com.wakit.app.ui.SideButton

/** What was moved away, for 7 days. */
@Composable
fun BinScreen(
    state: CleanState,
    actions: CleanActions,
    onClose: () -> Unit,
) {
    var isAsking by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the open dialog in here
    val now = remember(state.bin) { System.currentTimeMillis() }
    val days = remember(state.bin) { state.bin.associate { it.file.id to it.daysLeft(now).toInt() } }
    val chosen = state.bin.count { it.file.id in state.chosen }
    ChoosePage(
        title = stringResource(R.string.bin),
        chosen = chosen,
        actions = actions,
        all = days.keys,
        onClose = onClose,
        bottom = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                when {
                    state.moving != null ->
                        MovingLine(
                            state.moving,
                            actions,
                            if (state.isEmptying) R.string.deleting else R.string.moving,
                        )
                    chosen > 0 ->
                        MainButton(
                            R.drawable.ic_restore_from_trash,
                            stringResource(R.string.put_back),
                            actions.onPutBack,
                        )
                    state.bin.isNotEmpty() ->
                        SideButton(R.drawable.ic_delete_forever, stringResource(R.string.empty_now), {
                            isAsking =
                                true
                        })
                }
            }
        },
    ) { modifier ->
        if (state.bin.isEmpty()) {
            Message(R.drawable.ic_delete, stringResource(R.string.bin_empty), modifier)
        } else {
            BinList(state, days, actions, modifier)
        }
    }
    if (isAsking) {
        val count = state.bin.size
        val title = pluralStringResource(R.plurals.delete_forever, count, count)
        DeleteDialog(title, stringResource(R.string.cannot_be_undone), {
            isAsking = false
            actions.onEmptyBin()
        }) { isAsking = false }
    }
}

@Composable
private fun BinList(
    state: CleanState,
    days: Map<String, Int>,
    actions: CleanActions,
    modifier: Modifier,
) = FileList(state.bin.map { it.file }, stringResource(R.string.bin_hint), state, actions, modifier) { file ->
    days[file.id]?.let { pluralStringResource(R.plurals.days_left, it, it) }
}

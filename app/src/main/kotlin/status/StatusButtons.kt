package com.wakit.app.status

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.ProgressLine
import com.wakit.app.ui.SideButton

/** What can be done with the chosen statuses. */
@Composable
internal fun ChosenButtons(
    state: StatusState,
    actions: StatusActions,
) {
    val chosen = state.shown.filter { it.link in state.chosen }
    val share = stringResource(R.string.share)
    if (state.saving != null) {
        val text = stringResource(R.string.saving_of, state.saving.done, state.saving.total)
        ProgressLine(text, state.saving, actions.onStopSaving)
    } else if (state.showsSaved) {
        MainButton(R.drawable.ic_share, share, { actions.onShare(chosen) })
    } else {
        val name = pluralStringResource(R.plurals.save_count, chosen.size, chosen.size)
        MainButton(R.drawable.ic_download, name, { actions.onSave(chosen) })
        SideButton(R.drawable.ic_share, share, { actions.onShare(chosen) })
    }
}

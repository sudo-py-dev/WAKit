package com.wakit.app.update

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.settings.REPOSITORY
import com.wakit.app.settings.SettingsGroup
import com.wakit.app.settings.SettingsRow
import com.wakit.app.ui.SwitchRow

/** Always a file of our own page. */
val Release.download get() = "$REPOSITORY/releases/download/v$version/WAKit.apk"

@Composable
fun UpdateRows(
    state: UpdateState,
    onTurn: (Boolean) -> Unit,
    onLook: () -> Unit,
    onOpen: () -> Unit,
) = SettingsGroup(stringResource(R.string.updates)) {
    SwitchRow(
        R.drawable.ic_mobile_arrow_down,
        stringResource(R.string.update_by_itself),
        stringResource(R.string.update_by_itself_about),
        state.isOn,
        onTurn,
        isInGroup = true,
    )
    val newer = state.newer
    if (newer != null) {
        val title = stringResource(R.string.update_title, newer.version)
        SettingsRow(R.drawable.ic_download, title, stringResource(R.string.update_now), onClick = onOpen)
    } else {
        val about =
            when (state.answer) {
                Answer.NONE -> null
                Answer.LOOKING -> R.string.update_looking
                Answer.NEWEST -> R.string.update_newest
                Answer.FAILED -> R.string.update_failed
            }
        SettingsRow(
            R.drawable.ic_refresh,
            stringResource(R.string.update_look),
            about?.let { stringResource(it) },
            onClick = onLook,
        )
    }
}

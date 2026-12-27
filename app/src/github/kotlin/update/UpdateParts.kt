package com.wakit.app.update

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import com.wakit.app.R
import com.wakit.app.settings.REPOSITORY
import com.wakit.app.settings.SettingsGroup
import com.wakit.app.settings.SettingsRow
import com.wakit.app.ui.IconBadge
import com.wakit.app.ui.QuietButton
import com.wakit.app.ui.SwitchRow
import com.wakit.app.ui.theme.Corner

/** The browser gets the file, so WAKit needs no permission to install apps. */
val Release.download get() = "$REPOSITORY/releases/download/v$version/WAKit.apk"

/** Closing it in any other way is "Later". */
@Composable
fun UpdateDialog(
    release: Release,
    onIgnore: () -> Unit,
    onLater: () -> Unit,
    onDownload: () -> Unit,
) = AlertDialog(
    onDismissRequest = onLater,
    icon = { IconBadge(R.drawable.ic_mobile_arrow_down) },
    title = { Text(stringResource(R.string.update_title, release.version), textAlign = TextAlign.Center) },
    text = {
        Text(
            release.news.ifEmpty { stringResource(R.string.update_no_news) },
            Modifier.verticalScroll(rememberScrollState()),
            // The news are in English, also in a Hebrew app
            style = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
        )
    },
    confirmButton = { QuietButton(stringResource(R.string.download), onDownload) },
    dismissButton = {
        QuietButton(stringResource(R.string.later), onLater)
        QuietButton(stringResource(R.string.ignore), onIgnore)
    },
    shape = RoundedCornerShape(Corner.sheet),
)

@Composable
fun UpdateRows(
    state: UpdateState,
    onTurn: (Boolean) -> Unit,
    onLook: () -> Unit,
    onDownload: (Release) -> Unit,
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
        SettingsRow(R.drawable.ic_download, title, stringResource(R.string.download), R.drawable.ic_open_in_new) {
            onDownload(newer)
        }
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

package com.wakit.app.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import com.wakit.app.R
import com.wakit.app.settings.REPOSITORY
import com.wakit.app.settings.SettingsGroup
import com.wakit.app.settings.SettingsRow
import com.wakit.app.ui.Beside
import com.wakit.app.ui.ChoiceCard
import com.wakit.app.ui.IconBadge
import com.wakit.app.ui.RowCard
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.rememberFeel
import com.wakit.app.ui.theme.Space

/** The browser gets the file, so WAKit needs no permission to install apps. */
val Release.download get() = "$REPOSITORY/releases/download/v$version/WAKit.apk"

@Composable
fun UpdateCard(
    release: Release,
    onLater: () -> Unit,
    onDownload: () -> Unit,
) = ChoiceCard {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.l), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(R.drawable.ic_mobile_arrow_down)
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.update_title, release.version), style = MaterialTheme.typography.titleMedium)
            if (release.news.isNotEmpty()) {
                Text(
                    release.news,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
    Beside(
        { SideButton(R.drawable.ic_close, stringResource(R.string.later), onLater, it) },
        { SideButton(R.drawable.ic_download, stringResource(R.string.download), onDownload, it) },
    )
}

@Composable
fun UpdateRows(
    state: UpdateState,
    onTurn: (Boolean) -> Unit,
    onLook: () -> Unit,
    onDownload: (Release) -> Unit,
) = SettingsGroup(stringResource(R.string.updates)) {
    val feel = rememberFeel()
    RowCard(
        R.drawable.ic_mobile_arrow_down,
        stringResource(R.string.update_by_itself),
        stringResource(R.string.update_by_itself_about),
        {
            feel.turned(!state.isOn)
            onTurn(!state.isOn)
        },
        isInGroup = true,
        modifier =
            Modifier.semantics {
                role = Role.Switch
                toggleableState = ToggleableState(state.isOn)
            },
        control = { Switch(state.isOn, onCheckedChange = null) },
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

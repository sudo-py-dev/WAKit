package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import com.wakit.app.ui.theme.Tone

/** A row that is on or off. The whole row can be pressed. */
@Composable
fun SwitchRow(
    @DrawableRes icon: Int,
    title: String,
    about: String,
    isOn: Boolean,
    onTurn: (Boolean) -> Unit,
    tone: Tone = Tone.PLAIN,
    isInGroup: Boolean = false,
    below: @Composable () -> Unit = {},
) {
    val feel = rememberFeel()
    RowCard(
        icon,
        title,
        about,
        {
            feel.turned(!isOn)
            onTurn(!isOn)
        },
        tone = tone,
        isInGroup = isInGroup,
        modifier =
            Modifier.semantics {
                role = Role.Switch
                toggleableState = ToggleableState(isOn)
            },
        control = { Switch(isOn, onCheckedChange = null) },
        below = below,
    )
}

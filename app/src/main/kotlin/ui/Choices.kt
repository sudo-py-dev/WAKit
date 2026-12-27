package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.wakit.app.R
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

/** A switch between two or three views with very short names. */
@Composable
fun <T> Segments(
    choices: List<Pair<T, String>>,
    chosen: T,
    onChoose: (T) -> Unit,
) = SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
    choices.forEachIndexed { index, (value, name) ->
        SegmentedButton(
            selected = value == chosen,
            onClick = { onChoose(value) },
            shape = SegmentedButtonDefaults.itemShape(index, choices.size, ControlShape),
            modifier = Modifier.heightIn(min = Size.touchMin),
        ) { Text(name) }
    }
}

/**
 * Shows the choice now, and opens the few others right there. [name] says what is chosen.
 * With [shortIcon], big text shows only that icon, so a title beside it keeps its words whole.
 */
@Composable
fun <T> MenuButton(
    name: String,
    choices: List<Pair<T, String>>,
    chosen: T,
    onChoose: (T) -> Unit,
    @DrawableRes shortIcon: Int? = null,
) = Box {
    var isOpen by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the open menu in here
    val now = choices.firstOrNull { it.first == chosen }?.second.orEmpty()
    if (shortIcon != null && LocalDensity.current.fontScale >= BIG_TEXT) {
        IconAction(shortIcon, "$name, $now", Modifier.atEdge(end = true)) { isOpen = true }
    } else {
        FilledTonalButton(
            { isOpen = true },
            Modifier.semantics { contentDescription = "$name, $now" },
            shape = ControlShape,
        ) {
            Text(now)
            Icon(
                painterResource(R.drawable.ic_keyboard_arrow_down),
                null,
                Modifier.padding(start = Space.xs).size(Size.iconSmall),
            )
        }
    }
    DropdownMenu(isOpen, { isOpen = false }, shape = ControlShape) {
        choices.forEach { (value, text) ->
            val isChosen = value == chosen
            DropdownMenuItem(
                text = { Text(text) },
                onClick = {
                    isOpen = false
                    onChoose(value)
                },
                modifier = Modifier.semantics { selected = isChosen },
                trailingIcon = if (isChosen) ({ Icon(painterResource(R.drawable.ic_check), null) }) else null,
            )
        }
    }
}

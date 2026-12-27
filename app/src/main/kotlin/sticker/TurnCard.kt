package com.wakit.app.sticker

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.wakit.app.R
import com.wakit.app.ui.ChoiceCard
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.atEdge
import com.wakit.app.ui.rememberFeel
import kotlin.math.roundToInt

/** A quarter with one press, or any angle with the slider. */
@Composable
internal fun TurnCard(
    look: Look,
    onLook: (Look) -> Unit,
) = ChoiceCard {
    val feel = rememberFeel()
    val name = stringResource(R.string.rotate)
    Row(Modifier.atEdge(end = true), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.degrees, look.turn.roundToInt()), style = MaterialTheme.typography.titleMedium)
        IconAction(R.drawable.ic_rotate_right, stringResource(R.string.rotate_quarter)) {
            feel.step()
            onLook(look.turnedBy(QUARTER))
        }
    }
    val slider = rememberSliderState(look.turn, trackRange = -HALF_TURN..HALF_TURN)
    slider.value = look.turn
    Slider(
        state = slider,
        onValueChange = {
            val next = snapped(it)
            if (next != look.turn && next % QUARTER == 0f) feel.step()
            onLook(look.copy(turn = next))
        },
        modifier = Modifier.semantics { contentDescription = name },
    )
}

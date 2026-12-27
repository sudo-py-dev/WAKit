package com.wakit.app.split

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.wakit.app.R
import com.wakit.app.ui.QuietButton
import com.wakit.app.ui.rememberFeel
import com.wakit.app.ui.theme.Corner
import kotlin.math.roundToInt

private const val STEP = 5

/** Any length in steps of 5 seconds. */
@Composable
fun LengthDialog(
    seconds: Int,
    onChoose: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val slider =
        rememberSliderState(
            value = seconds.toFloat(),
            steps = (PART_SECONDS.last - PART_SECONDS.first) / STEP - 1,
            trackRange = PART_SECONDS.first.toFloat()..PART_SECONDS.last.toFloat(),
        )
    val feel = rememberFeel()
    val chosen = slider.value.roundToInt()
    val title = stringResource(R.string.part_length)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            Column {
                Text(stringResource(R.string.seconds, chosen), style = MaterialTheme.typography.headlineMedium)
                Slider(
                    state = slider,
                    onValueChange = {
                        if (it != slider.value) feel.step()
                        slider.value = it
                    },
                    modifier =
                        Modifier.semantics {
                            contentDescription =
                                title
                        },
                )
            }
        },
        confirmButton = { QuietButton(stringResource(R.string.done), { onChoose(chosen) }) },
        dismissButton = { QuietButton(stringResource(R.string.cancel), onClose) },
        shape = RoundedCornerShape(Corner.sheet),
    )
}

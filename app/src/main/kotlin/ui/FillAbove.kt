package com.wakit.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp

/** [above] gets all the height that [below] leaves, so no hole stays. Under [least] the two scroll together. */
@Composable
fun FillAbove(
    least: Dp,
    modifier: Modifier = Modifier,
    above: @Composable () -> Unit,
    below: @Composable () -> Unit,
) = BoxWithConstraints(modifier) {
    val window = maxHeight
    Layout(
        {
            Box(propagateMinConstraints = true) { above() }
            Box(propagateMinConstraints = true) { below() }
        },
        Modifier.verticalScroll(rememberScrollState()),
    ) { (first, second), limits ->
        val low = second.measure(limits.copy(minHeight = 0))
        val high = first.measure(limits.copy(minHeight = maxOf(window.roundToPx() - low.height, least.roundToPx())))
        layout(limits.maxWidth, high.height + low.height) {
            high.place(0, 0)
            low.place(0, high.height)
        }
    }
}

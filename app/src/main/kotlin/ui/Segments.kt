package com.wakit.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Motion
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

internal val SMALLEST = 10.sp

/** One side of a bar. [spoken] says it in whole words when [text] is short. */
class Segment<T>(
    val value: T,
    val text: String,
    val spoken: String = text,
)

class SegmentColors(
    val bar: Color,
    val word: Color,
    val chosen: Color,
    val chosenWord: Color,
)

/** One bar with a few sides and very short names. The mark slides to the chosen one. */
@Composable
fun <T> Segments(
    sides: List<Segment<T>>,
    chosen: T,
    colors: SegmentColors =
        MaterialTheme.colorScheme.run { SegmentColors(surfaceVariant, onSurface, primary, onPrimary) },
    onChoose: (T) -> Unit,
) {
    val feel = rememberFeel()
    val now = sides.indexOfFirst { it.value == chosen }.coerceAtLeast(0)
    val place = animateFloatAsState(now.toFloat(), Motion.touch(), label = "side")
    Row(
        Modifier
            .fillMaxWidth()
            .background(colors.bar, ControlShape)
            .padding(Space.xs)
            .selectableGroup()
            .drawBehind {
                val wide = size.width / sides.size
                // The spring may go a little too far, but never out of the bar
                val at = place.value.coerceIn(0f, sides.lastIndex.toFloat())
                val left = wide * if (layoutDirection == LayoutDirection.Rtl) sides.lastIndex - at else at
                val round = CornerRadius(Corner.control.toPx())
                drawRoundRect(colors.chosen, Offset(left, 0f), size.copy(width = wide), round)
            },
    ) {
        sides.forEachIndexed { index, side ->
            Box(
                Modifier
                    .weight(1f)
                    .clip(ControlShape)
                    .selectable(index == now, role = Role.RadioButton) {
                        if (index != now) feel.step()
                        onChoose(side.value)
                    }.heightIn(min = Size.touchMin)
                    .padding(horizontal = Space.xs),
                Alignment.Center,
            ) {
                Text(
                    side.text,
                    if (side.spoken == side.text) Modifier else Modifier.semantics { contentDescription = side.spoken },
                    color = if (index == now) colors.chosenWord else colors.word,
                    // A short name stays whole, also with big text
                    autoSize = TextAutoSize.StepBased(SMALLEST, MaterialTheme.typography.titleMedium.fontSize),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

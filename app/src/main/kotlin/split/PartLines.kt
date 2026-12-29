package com.wakit.app.split

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.LayoutDirection
import com.wakit.app.ui.theme.OnPicture
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Size as AppSize

/** More than this, and each line would be too thin to see. Then one line stands for all. */
internal const val MOST_LINES = 30

/** One line for each part, as above a status, and as long as its part. [filled] is from 0 to 1. */
@Composable
internal fun PartLines(
    parts: List<Part>,
    filled: (Part) -> Float,
) = Canvas(Modifier.fillMaxWidth().height(AppSize.line)) {
    // Time runs with the reading, so in Hebrew it starts on the right
    scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f) {
        val all = parts.sumOf { it.lengthMs }.toFloat()
        if (parts.size > MOST_LINES) {
            line(0f, size.width, parts.sumOf { (it.lengthMs * filled(it)).toDouble() }.toFloat() / all)
        } else {
            val gap = Space.xs.toPx()
            val room = size.width - gap * (parts.size - 1)
            parts.forEachIndexed { index, part ->
                line(room * part.startMs / all + gap * index, room * part.lengthMs / all, filled(part))
            }
        }
    }
}

private fun DrawScope.line(
    left: Float,
    wide: Float,
    filled: Float,
) {
    val round = CornerRadius(size.height / 2)
    drawRoundRect(OnPicture.line, Offset(left, 0f), Size(wide, size.height), round)
    if (filled > 0f) drawRoundRect(OnPicture.sign, Offset(left, 0f), Size(wide * filled, size.height), round)
}

/** How much of [part] is made. */
internal fun SplitState.made(part: Part): Float =
    when {
        part.number in done -> 1f
        work is Work.Making && work.part == part.number -> work.progress
        else -> 0f
    }

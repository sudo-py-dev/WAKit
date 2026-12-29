package com.wakit.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.offset
import com.wakit.app.R
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

/** A screen: its title, a middle that can scroll by itself, and the main button always near the thumb. */
@Composable
fun Page(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    isChoosing: Boolean = false,
    action: @Composable () -> Unit = {},
    bottom: (@Composable () -> Unit)? = null,
    content: @Composable (Modifier) -> Unit,
) = Box(modifier.windowInsetsPadding(WindowInsets.safeDrawing), Alignment.TopCenter) {
    Column(Modifier.widthIn(max = Size.contentMax).padding(horizontal = Space.l)) {
        Row(
            // The arrow itself, not the space to press around it, is on the line of what is below
            Modifier
                .fillMaxWidth()
                .heightIn(min = Size.mainButton)
                .padding(vertical = Space.xs)
                .atEdge(start = onBack != null),
            Arrangement.spacedBy(Space.xs),
            Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                val icon = if (isChoosing) R.drawable.ic_close else R.drawable.ic_arrow_back
                IconAction(icon, stringResource(if (isChoosing) R.string.close else R.string.back), onClick = onBack)
            }
            Text(
                title,
                Modifier.weight(1f).semantics { heading() },
                overflow = TextOverflow.Ellipsis,
                maxLines = 2,
                style = MaterialTheme.typography.headlineSmall,
            )
            action()
        }
        content(Modifier.weight(1f).fillMaxWidth())
        if (bottom != null) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = Space.m),
                Arrangement.spacedBy(Space.s),
                Alignment.CenterHorizontally,
            ) { bottom() }
        }
    }
}

/** Moves the empty space around an icon out of the page, so the icon itself ends on the line of the page. */
fun Modifier.atEdge(
    start: Boolean = false,
    end: Boolean = false,
) = layout { measurable, limits ->
    val space = EMPTY_AROUND_ICON.roundToPx()
    val more = (if (start) space else 0) + (if (end) space else 0)
    val placed = measurable.measure(limits.offset(horizontal = more))
    layout((placed.width - more).coerceAtLeast(0), placed.height) { placed.placeRelative(if (start) -space else 0, 0) }
}

private val EMPTY_AROUND_ICON = (Size.touchMin - Size.icon) / 2

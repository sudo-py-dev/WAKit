package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import com.wakit.app.R
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

internal val ControlShape = RoundedCornerShape(Corner.control)

/** The one main thing of a screen. */
@Composable
fun MainButton(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) = Button(onClick, modifier.fillMaxWidth().heightIn(min = Size.mainButton), enabled, shape = ControlShape) {
    IconAndText(icon, text, MaterialTheme.typography.titleMedium, Size.icon)
}

/** Another thing to do here, softer than the main one. */
@Composable
fun SideButton(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = FilledTonalButton(
    onClick,
    modifier.fillMaxWidth().heightIn(min = Size.touchMin),
    shape = ControlShape,
    contentPadding = PaddingValues(horizontal = Space.m, vertical = Space.s),
) {
    IconAndText(icon, text, MaterialTheme.typography.labelLarge)
}

/** Without an icon only in a dialog, where the words are the answer. */
@Composable
fun QuietButton(
    text: String,
    onClick: () -> Unit,
    @DrawableRes icon: Int? = null,
) = TextButton(onClick, Modifier.heightIn(min = Size.touchMin), shape = ControlShape) {
    IconAndText(icon, text, MaterialTheme.typography.labelLarge)
}

@Composable
private fun IconAndText(
    @DrawableRes icon: Int?,
    text: String,
    style: TextStyle,
    iconSize: Dp = Size.iconSmall,
) {
    if (icon != null) Icon(painterResource(icon), null, Modifier.padding(end = Space.s).size(iconSize))
    Text(text, style = style, textAlign = TextAlign.Center)
}

/** Side by side and equally high. With big text one below the other, so no word is broken. */
@Composable
fun Beside(vararg parts: @Composable (Modifier) -> Unit) =
    if (LocalDensity.current.fontScale >= BIG_TEXT) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.m)) { parts.forEach { it(Modifier.fillMaxWidth()) } }
    } else {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(Space.m)) {
            parts.forEach { it(Modifier.weight(1f).fillMaxHeight()) }
        }
    }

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

@Composable
fun IconAction(
    @DrawableRes icon: Int,
    name: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) = IconButton(onClick, modifier.size(Size.touchMin)) { Icon(painterResource(icon), contentDescription = name) }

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

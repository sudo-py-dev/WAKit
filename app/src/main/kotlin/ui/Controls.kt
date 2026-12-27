package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.wakit.app.R
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

private val ControlShape = RoundedCornerShape(Corner.control)

@Composable
fun MainButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) = Button(onClick, modifier.fillMaxWidth().heightIn(min = Size.mainButton), enabled, shape = ControlShape) {
    Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
}

@Composable
fun QuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = TextButton(onClick, modifier.heightIn(min = Size.touchMin), shape = ControlShape) {
    Text(text, textAlign = TextAlign.Center)
}

@Composable
fun AppChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(text, Modifier.padding(vertical = Space.m)) },
    modifier = modifier,
    shape = ControlShape,
    colors =
        FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    border = null,
)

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
            Modifier.fillMaxWidth().heightIn(min = Size.mainButton),
            Arrangement.spacedBy(Space.xs),
            Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                val icon = if (isChoosing) R.drawable.ic_close else R.drawable.ic_arrow_back
                IconAction(icon, stringResource(if (isChoosing) R.string.close else R.string.back), onBack)
            }
            Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
            action()
        }
        content(Modifier.weight(1f).fillMaxWidth())
        if (bottom != null) Column(Modifier.padding(vertical = Space.m), content = { bottom() })
    }
}

@Composable
fun IconAction(
    @DrawableRes icon: Int,
    name: String,
    onClick: () -> Unit,
) = IconButton(onClick, Modifier.size(Size.touchMin)) { Icon(painterResource(icon), contentDescription = name) }

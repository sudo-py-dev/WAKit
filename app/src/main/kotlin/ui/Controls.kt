package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Motion
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

internal val ControlShape = RoundedCornerShape(Corner.control)

/** Gives way a little under the finger, and springs back. */
@Composable
fun Modifier.givesWay(touch: InteractionSource): Modifier {
    val isPressed by touch.collectIsPressedAsState()
    val scale = animateFloatAsState(if (isPressed) PRESSED else 1f, Motion.touch(), label = "press")
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

private const val PRESSED = 0.96f

/** The one main thing of a screen. */
@Composable
fun MainButton(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
) {
    val touch = remember { MutableInteractionSource() }
    Button(
        onClick,
        modifier.fillMaxWidth().heightIn(min = Size.mainButton).givesWay(touch),
        enabled,
        shape = ControlShape,
        colors = colors,
        interactionSource = touch,
    ) {
        IconAndText(icon, text, MaterialTheme.typography.titleMedium, Size.icon)
    }
}

/** Another thing to do here, softer than the main one. */
@Composable
fun SideButton(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val touch = remember { MutableInteractionSource() }
    FilledTonalButton(
        onClick,
        modifier.fillMaxWidth().heightIn(min = Size.touchMin).givesWay(touch),
        shape = ControlShape,
        contentPadding = PaddingValues(horizontal = Space.m, vertical = Space.s),
        interactionSource = touch,
    ) {
        IconAndText(icon, text, MaterialTheme.typography.labelLarge)
    }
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
internal fun IconAndText(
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

@Composable
fun IconAction(
    @DrawableRes icon: Int,
    name: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) = IconButton(onClick, modifier.size(Size.touchMin)) { Icon(painterResource(icon), contentDescription = name) }

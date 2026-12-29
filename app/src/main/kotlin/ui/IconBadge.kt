package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Tone

/** An icon on its own soft color. */
@Composable
fun IconBadge(
    @DrawableRes icon: Int,
    tone: Tone = Tone.PLAIN,
    size: Dp = Size.badge,
    shape: Shape = CircleShape,
) = IconBadge(icon, tone.soft, tone.strong, size, shape)

@Composable
fun IconBadge(
    @DrawableRes icon: Int,
    back: Color,
    sign: Color,
    size: Dp = Size.badge,
    shape: Shape = CircleShape,
) = Box(Modifier.size(size).background(back, shape), Alignment.Center) {
    Icon(painterResource(icon), null, Modifier.size(size * ICON_PART), sign)
}

/** How much of the badge the icon fills: 22 of 40, so its corners stay inside the circle. */
private const val ICON_PART = 0.55f

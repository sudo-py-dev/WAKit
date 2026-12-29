package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

/** A small tool, one of a few in a row. With big text it is a whole row, that also shows [about]. */
@Composable
fun ToolButton(
    @DrawableRes icon: Int,
    title: String,
    about: String,
    tone: Tone,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    if (LocalDensity.current.fontScale >= BIG_TEXT) {
        return RowCard(icon, title, about, onClick, modifier, tone, isInGroup = true)
    }
    val touch = remember { MutableInteractionSource() }
    Column(
        modifier
            .givesWay(touch)
            .clip(RoundedCornerShape(Corner.card))
            .clickable(touch, ripple(), role = Role.Button, onClick = onClick)
            .semantics { stateDescription = about }
            .padding(horizontal = Space.xs, vertical = Space.m),
        Arrangement.spacedBy(Space.s),
        Alignment.CenterHorizontally,
    ) {
        IconBadge(icon, tone)
        Text(title, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
    }
}

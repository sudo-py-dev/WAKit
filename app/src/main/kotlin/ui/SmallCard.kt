package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

/** A small tool. Two of them stand side by side. */
@Composable
fun SmallCard(
    @DrawableRes icon: Int,
    title: String,
    about: String,
    tone: Tone,
    modifier: Modifier,
    onClick: () -> Unit,
) = Surface(
    onClick,
    modifier,
    shape = RoundedCornerShape(Corner.card),
    color = MaterialTheme.colorScheme.surfaceContainer,
) {
    Column(Modifier.padding(Space.l), Arrangement.spacedBy(Space.xs)) {
        IconBadge(icon, tone)
        Text(title, Modifier.padding(top = Space.xs), style = MaterialTheme.typography.titleMedium)
        Text(
            about,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

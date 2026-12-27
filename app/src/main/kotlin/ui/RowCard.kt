package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import com.wakit.app.R
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Space

/** With text this big, there is no place for the value beside the title. */
private const val BIG_TEXT = 1.5f

/** A whole row to press, that opens something. */
@Composable
fun RowCard(
    @DrawableRes icon: Int,
    title: String,
    about: String,
    onClick: () -> Unit,
    value: String? = null,
    below: @Composable () -> Unit = {},
) = Surface(
    onClick,
    Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(Corner.card),
    color = MaterialTheme.colorScheme.surfaceContainer,
) {
    val isBigText = LocalDensity.current.fontScale >= BIG_TEXT
    Column(Modifier.padding(Space.l), Arrangement.spacedBy(Space.s)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.l), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(about, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (value != null && isBigText) Text(value, style = MaterialTheme.typography.titleMedium)
            }
            if (value != null && !isBigText) Text(value, style = MaterialTheme.typography.titleMedium)
            Icon(painterResource(R.drawable.ic_chevron_right), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        below()
    }
}

package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.wakit.app.R
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

/** Rows that belong together, in one rounded card. */
@Composable
fun Group(rows: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.clip(RoundedCornerShape(Corner.card)), Arrangement.spacedBy(Space.hair), content = rows)

/** The same, under their name. */
@Composable
fun Group(
    title: String,
    rows: @Composable ColumnScope.() -> Unit,
) = Column {
    GroupTitle(title)
    Group(rows)
}

@Composable
fun GroupTitle(title: String) =
    Text(
        title,
        Modifier.padding(start = Space.l, top = Space.l, bottom = Space.s).semantics { heading() },
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall,
    )

/** With text this big, there is no place for two things side by side. */
const val BIG_TEXT = 1.5f

/** A whole row to press, that opens something. */
@Composable
fun RowCard(
    @DrawableRes icon: Int,
    title: String,
    about: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.PLAIN,
    value: String? = null,
    isInGroup: Boolean = false,
    @DrawableRes end: Int = R.drawable.ic_chevron_right,
    control: (@Composable () -> Unit)? = null,
    below: @Composable () -> Unit = {},
) = Surface(
    onClick,
    modifier.fillMaxWidth(),
    shape = if (isInGroup) RectangleShape else RoundedCornerShape(Corner.card),
    color = MaterialTheme.colorScheme.surfaceContainer,
) {
    val isBigText = LocalDensity.current.fontScale >= BIG_TEXT
    Column(Modifier.padding(Space.l), Arrangement.spacedBy(Space.s)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.l), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, tone)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (about != null) {
                    Text(
                        about,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (value != null && isBigText) Text(value, style = MaterialTheme.typography.titleMedium)
            }
            if (value != null && !isBigText) Text(value, style = MaterialTheme.typography.titleMedium)
            if (control != null) {
                control()
            } else {
                Icon(painterResource(end), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        below()
    }
}

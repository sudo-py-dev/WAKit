package com.wakit.app.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.wakit.app.R
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Space

@Composable
fun SettingsGroup(
    title: String,
    rows: @Composable ColumnScope.() -> Unit,
) = Column {
    Text(
        title,
        Modifier.padding(start = Space.l, top = Space.l, bottom = Space.s).semantics { heading() },
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall,
    )
    Surface(Modifier.fillMaxWidth(), RoundedCornerShape(Corner.card), MaterialTheme.colorScheme.surfaceContainer) {
        Column(content = rows)
    }
}

/** Opens something. The value now is under the title. A link that leaves the app gets its own end icon. */
@Composable
fun SettingsRow(
    @DrawableRes icon: Int,
    title: String,
    value: String? = null,
    @DrawableRes end: Int = R.drawable.ic_chevron_right,
    onClick: () -> Unit,
) = ListItem(
    onClick = onClick,
    leadingContent = { Icon(painterResource(icon), contentDescription = null) },
    supportingContent = value?.let { { Text(it) } },
    trailingContent = { Icon(painterResource(end), contentDescription = null) },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
) { Text(title) }

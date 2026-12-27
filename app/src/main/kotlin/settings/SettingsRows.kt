package com.wakit.app.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.wakit.app.R
import com.wakit.app.ui.Group
import com.wakit.app.ui.RowCard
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
    Group(rows)
}

/** Opens something. The value now is under the title. A link that leaves the app gets its own end icon. */
@Composable
fun SettingsRow(
    @DrawableRes icon: Int,
    title: String,
    value: String? = null,
    @DrawableRes end: Int = R.drawable.ic_chevron_right,
    onClick: () -> Unit,
) = RowCard(icon, title, value, onClick, isInGroup = true, end = end)

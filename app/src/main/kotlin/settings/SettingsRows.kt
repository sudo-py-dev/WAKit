package com.wakit.app.settings

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import com.wakit.app.R
import com.wakit.app.ui.RowCard

/** Opens something. The value now is under the title. A link that leaves the app gets its own end icon. */
@Composable
fun SettingsRow(
    @DrawableRes icon: Int,
    title: String,
    value: String? = null,
    @DrawableRes end: Int = R.drawable.ic_chevron_right,
    onClick: () -> Unit,
) = RowCard(icon, title, value, onClick, isInGroup = true, end = end)

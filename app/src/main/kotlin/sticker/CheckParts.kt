package com.wakit.app.sticker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.ui.GroupTitle
import com.wakit.app.ui.QuietButton
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Space

@Composable
internal fun NotTakenRow(
    count: Int,
    onWhy: () -> Unit,
) = Row(
    Modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(Corner.card))
        .padding(start = Space.l, end = Space.xs, top = Space.xs, bottom = Space.xs),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(pluralStringResource(R.plurals.files_not_taken, count, count), Modifier.weight(1f))
    QuietButton(stringResource(R.string.why), onWhy)
}

@Composable
internal fun KindTitle(
    isMoving: Boolean,
    count: Int,
    note: String?,
) = Column {
    GroupTitle(stringResource(if (isMoving) R.string.kind_moving_count else R.string.kind_still_count, count))
    if (note != null) {
        Text(
            note,
            Modifier.padding(start = Space.l, bottom = Space.s),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
internal fun WhyDialog(
    broken: List<Draft>,
    onClose: () -> Unit,
) = AlertDialog(
    onDismissRequest = onClose,
    title = { Text(stringResource(R.string.not_taken_title)) },
    text = {
        Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
            broken.forEach { draft ->
                Column {
                    Text(draft.name, style = MaterialTheme.typography.titleSmall)
                    Text(draft.why.text())
                }
            }
        }
    },
    confirmButton = { QuietButton(stringResource(R.string.close), onClose) },
    shape = RoundedCornerShape(Corner.sheet),
)

@Composable
private fun Why?.text() =
    stringResource(
        when (this) {
            Why.ARCHIVE -> R.string.why_archive
            Why.NOT_A_STICKER -> R.string.why_not_a_sticker
            Why.TOO_BIG -> R.string.why_too_big
            Why.BROKEN, null -> R.string.why_broken
        },
    )

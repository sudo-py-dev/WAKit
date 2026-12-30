package com.wakit.app.clean

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.wakit.app.R
import com.wakit.app.ui.BigMark
import com.wakit.app.ui.PictureTile
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

val WhatsAppFile.isVideo get() = mime.startsWith("video/")

/** Photos and videos, big enough to know them. [note] is a word on the picture. */
@Composable
internal fun FileGrid(
    files: List<WhatsAppFile>,
    all: Set<String>,
    hint: String,
    state: CleanState,
    actions: CleanActions,
    modifier: Modifier,
    note: @Composable (WhatsAppFile) -> String?,
    onPreview: (WhatsAppFile) -> Unit,
) = LazyVerticalGrid(
    // Bigger text, bigger pictures: so a date stays on one line
    GridCells.Adaptive(Size.tile * LocalDensity.current.fontScale.coerceIn(1f, 1.25f)),
    modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(Space.m),
    horizontalArrangement = Arrangement.spacedBy(Space.s),
) {
    item(span = { GridItemSpan(maxLineSpan) }) { ChooseAll(hint, all, state, actions) }
    items(files, key = { it.id }) { file ->
        FileTile(file, note(file), file.id in state.chosen, actions, { onPreview(file) }) {
            if (state.moving == null) actions.onToggle(file.id)
        }
    }
}

@Composable
private fun FileTile(
    file: WhatsAppFile,
    note: String?,
    isChosen: Boolean,
    actions: CleanActions,
    onPreview: () -> Unit,
    onClick: () -> Unit,
) = Column {
    val date = dateOf(file)
    Box {
        PictureTile(
            spoken = spoken(file, note),
            icon = file.kind.icon,
            isChosen = isChosen,
            onClick = onClick,
            onHold = { actions.onOpenFile(file) },
            holdName = stringResource(R.string.open_file),
            badge = note,
            isVideo = file.isVideo,
            key = file.link,
        ) { actions.picture(file, false) }
        PreviewPress(Modifier.align(Alignment.TopStart), onPreview)
    }
    Text(size(file.size), style = MaterialTheme.typography.titleSmall)
    Text(date, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}

/** Only the corner of the picture. The rest of it chooses. */
@Composable
private fun PreviewPress(
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val name = stringResource(R.string.preview)
    Box(
        modifier
            .size(Size.touchMin)
            .clickable(null, null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = name },
    ) { BigMark(Modifier.padding(Space.s)) }
}

@Composable
internal fun dateOf(file: WhatsAppFile): String =
    DateUtils.formatDateTime(
        LocalContext.current,
        file.changed,
        DateUtils.FORMAT_NUMERIC_DATE or DateUtils.FORMAT_SHOW_YEAR,
    )

@Composable
internal fun spoken(
    file: WhatsAppFile,
    note: String?,
): String {
    val details = stringResource(R.string.file_details, size(file.size), dateOf(file))
    return listOfNotNull(file.name, details, note).joinToString()
}

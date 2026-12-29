package com.wakit.app.clean

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.wakit.app.R
import com.wakit.app.ui.IconBadge
import com.wakit.app.ui.Picture
import com.wakit.app.ui.PictureTile
import com.wakit.app.ui.PlayMark
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

val WhatsAppFile.isVideo get() = mime.startsWith("video/")
private val WhatsAppFile.hasPicture get() = isVideo || mime.startsWith("image/")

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
        PreviewButton(
            stringResource(R.string.preview_of, file.name),
            Modifier.align(Alignment.TopStart).padding(Space.xs),
            onPreview,
        )
    }
    Text(size(file.size), style = MaterialTheme.typography.titleSmall)
    Text(date, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}

/** Files of every kind, where the name matters. Only those in [all] can be chosen. */
@Composable
internal fun FileList(
    files: List<WhatsAppFile>,
    all: Set<String>,
    hint: String,
    state: CleanState,
    actions: CleanActions,
    modifier: Modifier,
    note: @Composable (WhatsAppFile) -> String?,
    onPreview: (WhatsAppFile) -> Unit,
) = LazyColumn(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
    item { ChooseAll(hint, all, state, actions) }
    items(files, key = { it.id }) { file ->
        FileRow(file, note(file), file.id in state.chosen, file.id in all, actions, { onPreview(file) }) {
            if (file.id in all && state.moving == null) actions.onToggle(file.id)
        }
    }
}

@Composable
private fun FileRow(
    file: WhatsAppFile,
    note: String?,
    isChosen: Boolean,
    canChoose: Boolean,
    actions: CleanActions,
    onPreview: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val spoken = spoken(file, note)
    val open = stringResource(R.string.open_file)
    Box(
        Modifier
            .clip(RoundedCornerShape(Corner.control))
            .background(if (isChosen) colors.secondaryContainer else colors.surfaceContainer)
            .combinedClickable(onLongClickLabel = open, onLongClick = { actions.onOpenFile(file) }, onClick = onClick)
            .semantics {
                contentDescription = spoken
                selected = isChosen
            },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(Space.s)
                .padding(end = Size.playSmall + Space.xs)
                .clearAndSetSemantics {},
            Arrangement.spacedBy(Space.m),
            Alignment.CenterVertically,
        ) {
            FilePicture(file, actions)
            Column(Modifier.weight(1f)) {
                Text(file.name, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
                // A short note stays on one line
                val details =
                    listOfNotNull(
                        stringResource(R.string.file_details, size(file.size), dateOf(file)),
                        note?.replace(' ', '\u00A0'),
                    )
                Text(
                    details.joinToString(" · "),
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (canChoose) Checkbox(isChosen, onCheckedChange = null, Modifier.padding(end = Space.s))
        }
        PreviewButton(
            stringResource(R.string.preview_of, file.name),
            Modifier.align(Alignment.CenterEnd).padding(end = Space.xs),
            onPreview,
        )
    }
}

@Composable
private fun FilePicture(
    file: WhatsAppFile,
    actions: CleanActions,
) {
    if (!file.hasPicture) return IconBadge(file.kind.icon, file.kind.tone, Size.thumb)
    Box(Modifier.size(Size.thumb), Alignment.Center) {
        Picture(file.link, file.kind.icon, Modifier.fillMaxSize()) { actions.picture(file, false) }
        if (file.isVideo) PlayMark(Modifier.size(Size.icon))
    }
}

@Composable
private fun dateOf(file: WhatsAppFile): String =
    DateUtils.formatDateTime(
        LocalContext.current,
        file.changed,
        DateUtils.FORMAT_NUMERIC_DATE or DateUtils.FORMAT_SHOW_YEAR,
    )

@Composable
private fun spoken(
    file: WhatsAppFile,
    note: String?,
): String {
    val details = stringResource(R.string.file_details, size(file.size), dateOf(file))
    return listOfNotNull(file.name, details, note).joinToString()
}

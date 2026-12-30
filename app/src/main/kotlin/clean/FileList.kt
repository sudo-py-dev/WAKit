package com.wakit.app.clean

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.wakit.app.R
import com.wakit.app.ui.IconBadge
import com.wakit.app.ui.Picture
import com.wakit.app.ui.PlayMark
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

/** A soft color for a chosen row, because the check box says it already. */
private const val CHOSEN = 0.45f

private val WhatsAppFile.hasPicture get() = isVideo || mime.startsWith("image/")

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
            .clip(RoundedCornerShape(Corner.picture))
            .background(
                lerp(colors.surfaceContainer, colors.secondaryContainer, if (isChosen) CHOSEN else 0f),
            ).combinedClickable(onLongClickLabel = open, onLongClick = { actions.onOpenFile(file) }, onClick = onClick)
            .semantics {
                contentDescription = spoken
                selected = isChosen
            },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(Space.s),
            Arrangement.spacedBy(Space.m),
            Alignment.CenterVertically,
        ) {
            FilePicture(file, actions, onPreview)
            Column(Modifier.weight(1f).clearAndSetSemantics {}) {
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
    }
}

/** The whole picture is the press that shows the file big, so nothing small stands beside the check box. */
@Composable
private fun FilePicture(
    file: WhatsAppFile,
    actions: CleanActions,
    onPreview: () -> Unit,
) {
    val name = stringResource(R.string.preview)
    val shape = RoundedCornerShape(Corner.picture)
    Box(
        Modifier
            .size(Size.thumb)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onPreview)
            .semantics { contentDescription = name },
        Alignment.Center,
    ) {
        if (file.hasPicture) {
            Picture(file.link, file.kind.icon, Modifier.fillMaxSize()) { actions.picture(file, false) }
            if (file.isVideo) PlayMark(Modifier.size(Size.icon))
        } else {
            IconBadge(file.kind.icon, file.kind.tone, Size.thumb, shape)
        }
    }
}

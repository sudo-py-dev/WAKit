package com.wakit.app.clean

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.wakit.app.R
import com.wakit.app.ui.Centered
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.LateLoading
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Message
import com.wakit.app.ui.Page
import com.wakit.app.ui.PictureTile
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

val WhatsAppFile.isVideo get() = mime.startsWith("video/")
private val WhatsAppFile.hasPicture get() = isVideo || mime.startsWith("image/")

/** The files of one kind. Of files that are there twice, the oldest cannot be chosen here. */
@Composable
fun FilesScreen(
    shelf: Shelf,
    state: CleanState,
    actions: CleanActions,
    onClose: () -> Unit,
) {
    val files = remember(state.files, state.copies, shelf) { state.on(shelf) }
    val free = remember(files) { if (shelf == Shelf.COPIES) state.extraCopies else files }
    val ids = remember(free) { free.map { it.id }.toSet() }
    val chosen = files.filter { it.id in state.chosen }
    ChoosePage(
        title = stringResource(shelf.title),
        chosen = chosen.size,
        actions = actions,
        all = ids,
        onClose = onClose,
        bottom = {
            when {
                state.moving != null -> Progress(state.moving)
                chosen.isNotEmpty() -> {
                    Text(
                        stringResource(R.string.gone_from_chat),
                        Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    MainButton(
                        stringResource(R.string.move_to_bin, size(chosen.sumOf { it.size })),
                        actions.onMoveToBin,
                    )
                }
            }
        },
    ) { modifier ->
        when {
            shelf == Shelf.COPIES && state.copies == null ->
                Centered(modifier) { LateLoading(stringResource(R.string.comparing)) }
            files.isEmpty() -> Message(R.drawable.ic_check, stringResource(R.string.no_files), modifier)
            else -> {
                val hint = if (shelf == Shelf.COPIES) R.string.copies_hint else R.string.files_hint
                val kept = stringResource(R.string.kept)
                FileGrid(files, stringResource(hint), state, actions, modifier, { it.id in ids }) { file ->
                    if (file.id in ids) null else kept
                }
            }
        }
    }
}

@Composable
internal fun ChoosePage(
    title: String,
    chosen: Int,
    actions: CleanActions,
    all: Set<String>,
    onClose: () -> Unit,
    bottom: @Composable () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val isChoosing = chosen > 0
    val chooseNone = { actions.onChooseOnly(emptyList()) }
    BackHandler(isChoosing, chooseNone)
    Page(
        if (isChoosing) pluralStringResource(R.plurals.chosen, chosen, chosen) else title,
        onBack = if (isChoosing) chooseNone else onClose,
        isChoosing = isChoosing,
        action = {
            if (all.isNotEmpty()) {
                IconAction(R.drawable.ic_select_all, stringResource(R.string.choose_all)) { actions.onChooseOnly(all) }
            }
        },
        bottom = bottom,
        content = content,
    )
}

/** [note] is a word on the picture. */
@Composable
internal fun FileGrid(
    files: List<WhatsAppFile>,
    hint: String,
    state: CleanState,
    actions: CleanActions,
    modifier: Modifier,
    canChoose: (WhatsAppFile) -> Boolean = { true },
    note: @Composable (WhatsAppFile) -> String?,
) = LazyVerticalGrid(
    // Bigger text, bigger pictures: so a date stays on one line
    GridCells.Adaptive(Size.tile * LocalDensity.current.fontScale.coerceIn(1f, 1.25f)),
    modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(Space.m),
    horizontalArrangement = Arrangement.spacedBy(Space.s),
) {
    item(span = { GridItemSpan(maxLineSpan) }) { Text(hint, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    items(files, key = { it.id }) { file ->
        FileTile(file, note(file), file.id in state.chosen, actions) {
            if (canChoose(file) && state.moving == null) actions.onToggle(file.id)
        }
    }
}

@Composable
private fun FileTile(
    file: WhatsAppFile,
    note: String?,
    isChosen: Boolean,
    actions: CleanActions,
    onClick: () -> Unit,
) = Column {
    val style = DateUtils.FORMAT_NUMERIC_DATE or DateUtils.FORMAT_SHOW_YEAR
    val date = DateUtils.formatDateTime(LocalContext.current, file.changed, style)
    val details = stringResource(R.string.file_details, size(file.size), date)
    PictureTile(
        spoken = listOfNotNull(file.name, details, note).joinToString(),
        icon =
            when (file.kind) {
                Kind.VIDEOS -> R.drawable.ic_movie
                Kind.PHOTOS -> R.drawable.ic_image
                Kind.VOICE -> R.drawable.ic_mic
                else -> R.drawable.ic_description
            },
        isChosen = isChosen,
        onClick = onClick,
        onHold = { actions.onOpenFile(file) },
        holdName = stringResource(R.string.open_file),
        badge = note,
        isVideo = file.isVideo,
        key = file.link,
    ) { if (file.hasPicture) actions.picture(file) else null }
    if (!file.hasPicture) Text(file.name, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
    Text(size(file.size), style = MaterialTheme.typography.titleSmall)
    Text(date, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun Progress(moving: Moving) =
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.s), Alignment.CenterHorizontally) {
        Text(stringResource(R.string.moving, moving.done, moving.total))
        LinearProgressIndicator({ moving.done.toFloat() / moving.total }, Modifier.fillMaxWidth())
    }

package com.wakit.app.clean

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.wakit.app.R
import com.wakit.app.folder.AppSwitch
import com.wakit.app.folder.BeforeFiles
import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Page
import com.wakit.app.ui.RowCard
import com.wakit.app.ui.theme.Space

class CleanActions(
    val onBack: () -> Unit = {},
    val onOpenFolder: () -> Unit = {},
    val onApp: (WhatsApp) -> Unit = {},
    val onToggle: (String) -> Unit = {},
    val onChooseOnly: (Collection<String>) -> Unit = {},
    val onMoveToBin: () -> Unit = {},
    val onPutBack: () -> Unit = {},
    val onEmptyBin: () -> Unit = {},
    val onOpenFile: (WhatsAppFile) -> Unit = {},
    val picture: suspend (WhatsAppFile) -> ImageBitmap? = { null },
)

@get:StringRes
val Shelf.title get() =
    when (this) {
        Shelf.VIDEOS -> R.string.videos
        Shelf.PHOTOS -> R.string.photos
        Shelf.VOICE -> R.string.voice_messages
        Shelf.DOCUMENTS -> R.string.documents
        Shelf.COPIES -> R.string.same_file_twice
        Shelf.BIGGEST -> R.string.biggest_files
    }

@get:DrawableRes
private val Shelf.icon get() =
    when (this) {
        Shelf.VIDEOS -> R.drawable.ic_movie
        Shelf.PHOTOS -> R.drawable.ic_image
        Shelf.VOICE -> R.drawable.ic_mic
        Shelf.DOCUMENTS, Shelf.BIGGEST -> R.drawable.ic_description
        Shelf.COPIES -> R.drawable.ic_copy
    }

@Composable
fun CleanScreen(
    state: CleanState,
    installed: List<WhatsApp>,
    actions: CleanActions,
) {
    var shelf by rememberSaveable { mutableStateOf<Shelf?>(null) } // why: Compose keeps what is open in here
    var showsBin by rememberSaveable { mutableStateOf(false) } // why: the same

    fun open(
        next: Shelf?,
        bin: Boolean = false,
    ) {
        actions.onChooseOnly(emptyList())
        shelf = next
        showsBin = bin
    }

    BackHandler(shelf != null || showsBin) { open(null) }
    val shown = shelf
    when {
        state.stage != Stage.READY ->
            BeforeFiles(stringResource(R.string.clean_up), state.stage, actions.onBack, actions.onOpenFolder) {
                AppSwitch(state.app, installed, actions.onApp)
            }
        showsBin -> BinScreen(state, actions) { open(null) }
        shown != null -> FilesScreen(shown, state, actions) { open(null) }
        else -> Overview(state, installed, actions, { open(null, bin = true) }) { open(it) }
    }
}

@Composable
private fun Overview(
    state: CleanState,
    installed: List<WhatsApp>,
    actions: CleanActions,
    onBin: () -> Unit,
    onShelf: (Shelf) -> Unit,
) = Page(
    stringResource(R.string.clean_up),
    onBack = actions.onBack,
    action = { AppSwitch(state.app, installed, actions.onApp) },
    bottom = {
        MainButton(
            stringResource(R.string.review_biggest),
            { onShelf(Shelf.BIGGEST) },
            enabled = state.files.isNotEmpty(),
        )
    },
) { modifier ->
    Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
        Total(remember(state.files) { state.files.sumOf { it.size } })
        Text(
            stringResource(R.string.nothing_chosen),
            Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Shelf.entries.filter { it.kind != null }.forEach { shelf ->
            val files = remember(state.files) { state.on(shelf) }
            ShelfRow(shelf, files) { onShelf(shelf) }
        }
        ShelfRow(Shelf.COPIES, state.extraCopies.takeIf { state.copies != null }) { onShelf(Shelf.COPIES) }
        RowCard(
            R.drawable.ic_delete,
            stringResource(R.string.bin),
            pluralStringResource(R.plurals.files, state.bin.size, state.bin.size),
            onBin,
            value = size(state.bin.sumOf { it.file.size }),
        )
    }
}

@Composable
private fun Total(bytes: Long) =
    Column(
        Modifier.fillMaxWidth().padding(vertical = Space.s).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(size(bytes), style = MaterialTheme.typography.displaySmall)
        Text(
            stringResource(R.string.used_by_whatsapp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }

/** Null files: the app still counts. */
@Composable
private fun ShelfRow(
    shelf: Shelf,
    files: List<WhatsAppFile>?,
    onClick: () -> Unit,
) = RowCard(
    shelf.icon,
    stringResource(shelf.title),
    if (files ==
        null
    ) {
        stringResource(R.string.comparing)
    } else {
        pluralStringResource(R.plurals.files, files.size, files.size)
    },
    onClick,
    value = files?.let { list -> size(list.sumOf { it.size }) },
)

/** The number and its unit stay on one line. */
@Composable
internal fun size(bytes: Long): String =
    Formatter.formatShortFileSize(LocalContext.current, bytes).replace(' ', '\u00A0')

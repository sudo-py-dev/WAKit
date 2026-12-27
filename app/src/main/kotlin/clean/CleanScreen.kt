package com.wakit.app.clean

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.folder.AppSwitch
import com.wakit.app.folder.BeforeFiles
import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp
import com.wakit.app.ui.Group
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Page
import com.wakit.app.ui.RowCard
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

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
private val Shelf.icon get() = if (this == Shelf.COPIES) R.drawable.ic_copy else kind.icon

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
            R.drawable.ic_cleaning_services,
            stringResource(R.string.review_biggest),
            { onShelf(Shelf.BIGGEST) },
            enabled = state.files.isNotEmpty(),
        )
    },
) { modifier ->
    Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
        SpaceCard(state.files, state.isCounting)
        Group {
            Shelf.entries.filter { it.kind != null }.forEach { shelf ->
                val files = remember(state.files) { state.on(shelf) }
                ShelfRow(shelf, files) { onShelf(shelf) }
            }
        }
        Group {
            ShelfRow(Shelf.COPIES, state.extraCopies.takeIf { state.copies != null }) { onShelf(Shelf.COPIES) }
            RowCard(
                R.drawable.ic_delete,
                stringResource(R.string.bin),
                pluralStringResource(R.plurals.files, state.bin.size, state.bin.size),
                onBin,
                value = size(state.bin.sumOf { it.file.size }),
                isInGroup = true,
            )
        }
    }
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
    files?.let { pluralStringResource(R.plurals.files, it.size, it.size) } ?: stringResource(R.string.comparing),
    onClick,
    tone = if (shelf == Shelf.COPIES) Tone.ROSE else shelf.kind.tone,
    value = files?.let { list -> size(list.sumOf { it.size }) },
    isInGroup = true,
)

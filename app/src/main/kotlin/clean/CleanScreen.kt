package com.wakit.app.clean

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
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
    val onRestore: () -> Unit = {},
    val onDeleteForever: (Set<String>) -> Unit = {},
    val onFindJunk: (again: Boolean) -> Unit = {},
    val onStopMoving: () -> Unit = {},
    val onStopSearch: () -> Unit = {},
    val onMonths: (Int) -> Unit = {},
    val onVideos: (Boolean) -> Unit = {},
    val onOpenFile: (WhatsAppFile) -> Unit = {},
    val picture: suspend (WhatsAppFile, isBig: Boolean) -> ImageBitmap? = { _, _ -> null },
)

@get:StringRes
val Shelf.title get() =
    when (this) {
        Shelf.VIDEOS -> R.string.videos
        Shelf.PHOTOS -> R.string.photos
        Shelf.VOICE -> R.string.voice_messages
        Shelf.DOCUMENTS -> R.string.documents
        Shelf.STICKERS, Shelf.OLD_STICKERS -> R.string.stickers
        Shelf.OLD_VIDEOS -> R.string.videos
        Shelf.OLD_CARDS -> R.string.ads_and_greetings
        Shelf.OLD_SCREENSHOTS -> R.string.screenshots
        Shelf.OLD_BLURRY -> R.string.blurry_photos
        Shelf.COPIES -> R.string.same_file_twice
        Shelf.BIGGEST -> R.string.biggest_files
    }

@get:DrawableRes
private val Shelf.icon get() =
    when (this) {
        Shelf.COPIES -> R.drawable.ic_copy
        Shelf.BIGGEST -> R.drawable.ic_hard_drive
        else -> junk?.icon ?: kind.icon
    }

private val Shelf.tone get() =
    when (this) {
        Shelf.COPIES -> Tone.ROSE
        Shelf.BIGGEST -> Tone.BLUE
        else -> junk?.tone ?: kind.tone
    }

/** What is open over the overview. A list of old junk opens over [JUNK]. */
private enum class Part { OVERVIEW, BIN, JUNK }

@Composable
fun CleanScreen(
    state: CleanState,
    installed: List<WhatsApp>,
    actions: CleanActions,
) {
    var shelf by rememberSaveable { mutableStateOf<Shelf?>(null) } // why: Compose keeps what is open in here
    var part by rememberSaveable { mutableStateOf(Part.OVERVIEW) } // why: the same

    fun open(
        nextPart: Part,
        next: Shelf? = null,
    ) {
        actions.onChooseOnly(emptyList())
        shelf = next
        part = nextPart
    }

    val shown = shelf
    val back = { open(if (shown?.junk == null) Part.OVERVIEW else Part.JUNK) }
    BackHandler(shown != null || part != Part.OVERVIEW, back)
    when {
        state.stage != Stage.READY ->
            BeforeFiles(stringResource(R.string.clean_up), state.stage, actions.onBack, actions.onOpenFolder) {
                AppSwitch(state.app, installed, actions.onApp)
            }
        shown != null -> FilesScreen(shown, state, actions, back)
        part == Part.BIN -> BinScreen(state, actions, back)
        part == Part.JUNK -> JunkScreen(state, actions, back) { open(Part.JUNK, it) }
        else -> Overview(state, installed, actions, ::open)
    }
}

@Composable
private fun Overview(
    state: CleanState,
    installed: List<WhatsApp>,
    actions: CleanActions,
    open: (Part, Shelf?) -> Unit,
) = Page(
    stringResource(R.string.clean_up),
    onBack = actions.onBack,
    action = { AppSwitch(state.app, installed, actions.onApp) },
    bottom = {
        Text(
            stringResource(R.string.old_junk_about),
            Modifier.fillMaxWidth().padding(bottom = Space.s),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        MainButton(
            R.drawable.ic_auto_delete,
            stringResource(R.string.find_old_junk),
            { open(Part.JUNK, null) },
            enabled = state.files.isNotEmpty(),
        )
    },
) { modifier ->
    Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
        SpaceCard(state.files, state.isCounting)
        Group {
            Shelf.entries.filter { it.kind != null }.forEach { shelf ->
                val files = remember(state.files) { state.on(shelf) }
                ShelfRow(shelf, files) { open(Part.OVERVIEW, shelf) }
            }
        }
        Group {
            val biggest = remember(state.files) { state.on(Shelf.BIGGEST) }
            ShelfRow(Shelf.BIGGEST, biggest) { open(Part.OVERVIEW, Shelf.BIGGEST) }
            ShelfRow(Shelf.COPIES, state.extraCopies.takeIf { state.copies != null }) {
                open(Part.OVERVIEW, Shelf.COPIES)
            }
            RowCard(
                R.drawable.ic_delete,
                stringResource(R.string.bin),
                pluralStringResource(R.plurals.files, state.bin.size, state.bin.size),
                { open(Part.BIN, null) },
                value = size(state.bin.sumOf { it.file.size }),
                isInGroup = true,
            )
        }
    }
}

/** Null files: the app still counts. */
@Composable
internal fun ShelfRow(
    shelf: Shelf,
    files: List<WhatsAppFile>?,
    onClick: () -> Unit,
) = RowCard(
    shelf.icon,
    stringResource(shelf.title),
    files?.let { pluralStringResource(R.plurals.files, it.size, it.size) } ?: stringResource(R.string.comparing),
    onClick,
    tone = shelf.tone,
    value = files?.let { list -> size(list.sumOf { it.size }) },
    isInGroup = true,
)

package com.wakit.app.sticker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.wakit.app.R
import com.wakit.app.ui.Beside
import com.wakit.app.ui.ControlShape
import com.wakit.app.ui.DeleteDialog
import com.wakit.app.ui.IconAction
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Page
import com.wakit.app.ui.QuietButton
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.atEdge
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

private const val MOST_NAME = 60

private enum class Asking { NAME, DELETE, STICKER }

/** One pack: its stickers, and the way to WhatsApp. */
@Composable
internal fun PackScreen(
    pack: Pack,
    actions: StickerActions,
) {
    var asking by rememberSaveable { mutableStateOf<Asking?>(null) } // why: Compose keeps the open dialog in here
    var bigId by rememberSaveable { mutableStateOf<Int?>(null) } // why: the same
    val big = pack.stickers.find { it.id == bigId }
    Page(
        pack.name,
        onBack = actions.onBack,
        action = {
            Row(Modifier.atEdge(end = true)) {
                IconAction(R.drawable.ic_edit, stringResource(R.string.rename)) { asking = Asking.NAME }
                IconAction(R.drawable.ic_delete, stringResource(R.string.delete_pack)) { asking = Asking.DELETE }
            }
        },
        bottom = { PackButtons(pack, actions) },
    ) { modifier ->
        LazyVerticalGrid(
            GridCells.Adaptive(Size.tile),
            modifier,
            verticalArrangement = Arrangement.spacedBy(Space.s),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    stringResource(if (pack.isAnimated) R.string.moving_hint else R.string.stickers_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            itemsIndexed(pack.stickers, key = { _, it -> it.id }) { number, sticker ->
                StickerTile(pack, sticker, number + 1, actions) {
                    if (pack.isAnimated) bigId = sticker.id else actions.onCrop(sticker)
                }
            }
        }
    }
    when (asking) {
        Asking.NAME ->
            NameDialog(pack.name, {
                asking = null
                actions.onRename(it)
            }) { asking = null }
        Asking.DELETE ->
            DeleteDialog(stringResource(R.string.delete_pack_title), stringResource(R.string.delete_pack_about), {
                asking = null
                actions.onDeletePack()
            }) { asking = null }
        Asking.STICKER ->
            DeleteDialog(stringResource(R.string.delete_sticker_title), stringResource(R.string.cannot_be_undone), {
                asking = null
                bigId = null
                big?.let(actions.onDelete)
            }) { asking = null }
        null -> if (big != null) BigSticker(pack, big, actions, { asking = Asking.STICKER }) { bigId = null }
    }
}

@Composable
private fun StickerTile(
    pack: Pack,
    sticker: Sticker,
    number: Int,
    actions: StickerActions,
    onClick: () -> Unit,
) {
    val name = stringResource(R.string.sticker_number, number)
    val modifier =
        Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(Corner.picture))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .semantics { contentDescription = name }
            .padding(Space.xs)
    if (pack.isAnimated) {
        StickerPlayer(sticker.file, modifier) { actions.playing(pack, sticker) }
    } else {
        StickerPicture(pack, sticker, actions, modifier)
    }
}

@Composable
private fun PackButtons(
    pack: Pack,
    actions: StickerActions,
) {
    val photos = stringResource(R.string.photos)
    val telegram = stringResource(R.string.telegram)
    when {
        pack.missing > 0 -> {
            Text(
                pluralStringResource(R.plurals.stickers_missing, pack.missing, pack.missing),
                Modifier.padding(bottom = Space.s),
                textAlign = TextAlign.Center,
            )
            Beside(
                { MainButton(R.drawable.ic_add_photo_alternate, photos, actions.onPhotos, it) },
                { SideButton(R.drawable.ic_send, telegram, actions.onTelegram, it) },
            )
        }
        else -> {
            MainButton(R.drawable.ic_add, stringResource(R.string.add_to_whatsapp), actions.onAddToWhatsApp)
            if (pack.room > 0) {
                Beside(
                    { SideButton(R.drawable.ic_add_photo_alternate, photos, actions.onPhotos, it) },
                    { SideButton(R.drawable.ic_send, telegram, actions.onTelegram, it) },
                )
            }
        }
    }
}

@Composable
internal fun NameDialog(
    name: String,
    onDone: (String) -> Unit,
    onClose: () -> Unit,
) {
    var typed by rememberSaveable { mutableStateOf(name) } // why: Compose keeps what is typed in here
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.pack_name)) },
        text = {
            OutlinedTextField(typed, { typed = it.take(MOST_NAME) }, singleLine = true, shape = ControlShape)
        },
        // An empty name keeps the old one
        confirmButton = { QuietButton(stringResource(R.string.done), { onDone(typed.ifBlank { name }) }) },
        dismissButton = { QuietButton(stringResource(R.string.cancel), onClose) },
        shape = RoundedCornerShape(Corner.sheet),
    )
}

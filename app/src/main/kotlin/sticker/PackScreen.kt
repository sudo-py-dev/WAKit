package com.wakit.app.sticker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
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
import com.wakit.app.work.Steps

private const val MOST_NAME = 60

private enum class Asking { NAME, DELETE }

/** One pack: its stickers, and the way to WhatsApp. */
@Composable
internal fun PackScreen(
    pack: Pack,
    adding: Steps?,
    actions: StickerActions,
) {
    var asking by rememberSaveable { mutableStateOf<Asking?>(null) } // why: Compose keeps the open dialog in here
    Page(
        pack.name,
        onBack = actions.onBack,
        action = {
            Row(Modifier.atEdge(end = true)) {
                IconAction(R.drawable.ic_edit, stringResource(R.string.rename)) { asking = Asking.NAME }
                IconAction(R.drawable.ic_delete, stringResource(R.string.delete_pack)) { asking = Asking.DELETE }
            }
        },
        bottom = { PackButtons(pack, adding, actions) },
    ) { modifier ->
        LazyVerticalGrid(
            GridCells.Adaptive(Size.tile),
            modifier,
            verticalArrangement = Arrangement.spacedBy(Space.s),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(stringResource(R.string.stickers_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            itemsIndexed(pack.stickers, key = { _, it -> it.id }) { number, sticker ->
                StickerTile(pack, sticker, number + 1, actions)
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
        null -> Unit
    }
}

@Composable
private fun StickerTile(
    pack: Pack,
    sticker: Sticker,
    number: Int,
    actions: StickerActions,
) {
    val name = stringResource(R.string.sticker_number, number)
    StickerPicture(
        pack,
        sticker,
        actions,
        Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(Corner.control))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { actions.onCrop(sticker) }
            .semantics { contentDescription = name }
            .padding(Space.xs),
    )
}

@Composable
private fun PackButtons(
    pack: Pack,
    adding: Steps?,
    actions: StickerActions,
) {
    val photos = stringResource(R.string.photos)
    val telegram = stringResource(R.string.telegram)
    when {
        adding != null -> AddingPhotos(adding, actions.onStop)
        pack.missing > 0 -> {
            Text(
                pluralStringResource(R.plurals.stickers_missing, pack.missing, pack.missing),
                Modifier.padding(bottom = Space.s),
                textAlign = TextAlign.Center,
            )
            Row(
                Modifier.height(Size.mainButton),
                horizontalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                MainButton(
                    R.drawable.ic_add_photo_alternate,
                    photos,
                    actions.onPhotos,
                    Modifier.weight(1f).fillMaxHeight(),
                )
                SideButton(R.drawable.ic_send, telegram, actions.onTelegram, Modifier.weight(1f).fillMaxHeight())
            }
        }
        else -> {
            MainButton(R.drawable.ic_add, stringResource(R.string.add_to_whatsapp), actions.onAddToWhatsApp)
            if (pack.room > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    SideButton(R.drawable.ic_add_photo_alternate, photos, actions.onPhotos, Modifier.weight(1f))
                    SideButton(R.drawable.ic_send, telegram, actions.onTelegram, Modifier.weight(1f))
                }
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

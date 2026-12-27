package com.wakit.app.sticker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.ui.Centered
import com.wakit.app.ui.LateLoading
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Message
import com.wakit.app.ui.Page
import com.wakit.app.ui.Picture
import com.wakit.app.ui.RowCard
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

/** So many stickers of a pack are shown in the list. */
private const val SHOWN = 5

class StickerActions(
    val picture: suspend (Pack, Sticker) -> ImageBitmap? = { _, _ -> null },
    val onBack: () -> Unit = {},
    val onOpen: (Pack) -> Unit = {},
    val onPhotos: () -> Unit = {},
    val onAddToWhatsApp: () -> Unit = {},
    val onRename: (String) -> Unit = {},
    val onDeletePack: () -> Unit = {},
    val onCrop: (Sticker) -> Unit = {},
    val onLook: (Look) -> Unit = {},
    val onCropDone: () -> Unit = {},
    val onRemove: () -> Unit = {},
)

/** The packs, or the one that is open, or the sticker that is being cropped. */
@Composable
fun StickersScreen(
    state: StickersState,
    actions: StickerActions,
) {
    val pack = state.open
    when {
        state.cropping != null -> CropScreen(state.cropping, actions)
        pack != null -> PackScreen(pack, state.adding, actions)
        else -> PacksScreen(state, actions)
    }
}

@Composable
private fun PacksScreen(
    state: StickersState,
    actions: StickerActions,
) = Page(
    stringResource(R.string.stickers),
    onBack = actions.onBack,
    bottom = {
        if (state.adding != null) {
            AddingPhotos(state.adding)
        } else {
            MainButton(R.drawable.ic_add_photo_alternate, stringResource(R.string.new_pack), actions.onPhotos)
        }
    },
) { modifier ->
    when {
        state.packs == null -> Centered(modifier) { LateLoading(stringResource(R.string.stickers)) }
        state.packs.isEmpty() -> Message(R.drawable.ic_sticky_note_2, stringResource(R.string.packs_none), modifier)
        else ->
            LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(Space.m)) {
                items(state.packs, key = { it.id }) { PackCard(it, actions) }
            }
    }
}

@Composable
private fun PackCard(
    pack: Pack,
    actions: StickerActions,
) = RowCard(
    R.drawable.ic_sticky_note_2,
    pack.name,
    pluralStringResource(R.plurals.stickers_count, pack.stickers.size, pack.stickers.size),
    { actions.onOpen(pack) },
    tone = Tone.ROSE,
) {
    if (pack.stickers.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            val shown = pack.stickers.take(SHOWN)
            shown.forEach { StickerPicture(pack, it, actions, Modifier.weight(1f).aspectRatio(1f)) }
            repeat(SHOWN - shown.size) { Row(Modifier.weight(1f)) {} }
        }
    }
}

@Composable
internal fun StickerPicture(
    pack: Pack,
    sticker: Sticker,
    actions: StickerActions,
    modifier: Modifier,
) = Picture(pack.id + sticker.file, R.drawable.ic_sticky_note_2, modifier, ContentScale.Fit) {
    actions.picture(pack, sticker)
}

@Composable
internal fun AddingPhotos(adding: Adding) {
    Text(
        stringResource(R.string.making_sticker, adding.done + 1, adding.all),
        style = MaterialTheme.typography.titleMedium,
    )
    LinearProgressIndicator({ adding.done / adding.all.toFloat() }, Modifier.fillMaxWidth().padding(vertical = Space.s))
}

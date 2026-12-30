package com.wakit.app.sticker

import android.graphics.drawable.Drawable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.wakit.app.ui.Page
import com.wakit.app.ui.Picture
import com.wakit.app.ui.RowCard
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

/** So many stickers of a pack are shown in the list. */
private const val SHOWN = 5

class StickerActions(
    val picture: suspend (Pack, Sticker) -> ImageBitmap? = { _, _ -> null },
    val onBack: () -> Unit = {},
    val onOpen: (Pack) -> Unit = {},
    val onPhotos: () -> Unit = {},
    val onTelegram: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onAddToWhatsApp: () -> Unit = {},
    val onRename: (String) -> Unit = {},
    val onDeletePack: () -> Unit = {},
    val onCrop: (Sticker) -> Unit = {},
    val onLook: (Look) -> Unit = {},
    val onCropDone: () -> Unit = {},
    val onRemove: () -> Unit = {},
    /** The same sticker, moving when it is a moving one. */
    val playing: suspend (Pack, Sticker) -> Drawable? = { _, _ -> null },
    val drawing: suspend (Draft) -> Drawable? = { null },
    val onDelete: (Sticker) -> Unit = {},
    val onToggle: (Draft) -> Unit = {},
    val onTarget: (String?) -> Unit = {},
    val onAddChosen: () -> Unit = {},
)

/** The packs, or the one that is open, or new stickers to check, or the one that is being cropped. */
@Composable
fun StickersScreen(
    state: StickersState,
    actions: StickerActions,
) {
    val pack = state.open
    when {
        state.cropping != null -> CropScreen(state.cropping, actions)
        state.check != null -> CheckScreen(state.check, state.packs.orEmpty(), actions)
        pack != null -> PackScreen(pack, actions)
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
    // Without a pack, the two ways to make one are explained in the middle
    bottom =
        if (state.packs.isNullOrEmpty()) {
            null
        } else {
            {
                MainButton(R.drawable.ic_add_photo_alternate, stringResource(R.string.new_pack), actions.onPhotos)
                SideButton(R.drawable.ic_send, stringResource(R.string.from_telegram), actions.onTelegram)
            }
        },
) { modifier ->
    when {
        state.packs == null -> Centered(modifier) { LateLoading(stringResource(R.string.stickers)) }
        state.packs.isEmpty() -> FirstPack(actions, modifier)
        else ->
            LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(Space.m)) {
                items(state.packs, key = { it.id }) { PackCard(it, actions) }
            }
    }
}

@Composable
private fun FirstPack(
    actions: StickerActions,
    modifier: Modifier,
) = Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
    Text(stringResource(R.string.packs_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
    RowCard(
        R.drawable.ic_add_photo_alternate,
        stringResource(R.string.from_photos),
        stringResource(R.string.from_photos_about),
        actions.onPhotos,
        tone = Tone.VIOLET,
    )
    RowCard(
        R.drawable.ic_send,
        stringResource(R.string.from_telegram),
        stringResource(R.string.from_telegram_about),
        actions.onTelegram,
        tone = Tone.BLUE,
    )
}

/** How many, if they move, and what WhatsApp still waits for. */
@Composable
private fun aboutOf(pack: Pack): String {
    val count = pluralStringResource(R.plurals.stickers_count, pack.stickers.size, pack.stickers.size)
    val moving = stringResource(R.string.kind_moving).takeIf { pack.isAnimated }
    val missing =
        if (pack.missing == 0) null else pluralStringResource(R.plurals.more_needed, pack.missing, pack.missing)
    return listOfNotNull(count, moving, missing).joinToString(" · ")
}

@Composable
private fun PackCard(
    pack: Pack,
    actions: StickerActions,
) = RowCard(
    R.drawable.ic_sticky_note_2,
    pack.name,
    aboutOf(pack),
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

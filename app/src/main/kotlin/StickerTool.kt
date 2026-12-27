package com.wakit.app

import android.app.Activity
import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.net.toUri
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.wakit.app.sticker.MOST_STICKERS
import com.wakit.app.sticker.StickerActions
import com.wakit.app.sticker.StickerResult
import com.wakit.app.sticker.StickersScreen
import com.wakit.app.sticker.StickersViewModel
import com.wakit.app.sticker.addPack
import com.wakit.app.sticker.isRefusal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val TILE_PX = 256

/** Connects Stickers with Android: the photo picker, and WhatsApp. */
@Composable
fun StickerTool(
    app: WakitApp,
    activity: MainActivity,
    say: Say,
    onBack: () -> Unit,
) {
    val model = remember { activity.stickersModel(app) }
    val state by model.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    fun tell(
        text: String,
        isGood: Boolean = false,
    ) {
        scope.launch { say(text, isGood = isGood) }
    }

    val picker =
        rememberLauncherForActivityResult(PickMultipleVisualMedia(MOST_STICKERS)) { photos ->
            model.add(photos, activity.newPackName(app))
        }
    val whatsApp =
        rememberLauncherForActivityResult(StartActivityForResult()) { answer ->
            when {
                answer.resultCode == Activity.RESULT_OK -> tell(activity.getString(R.string.pack_added), isGood = true)
                answer.data.isRefusal() -> tell(activity.getString(R.string.pack_refused))
            }
        }
    val add =
        rememberWithWhatsApp(app, activity) { with ->
            model.state.value.open?.let {
                try {
                    whatsApp.launch(addPack(activity, it, with))
                } catch (_: ActivityNotFoundException) {
                    tell(activity.getString(R.string.no_whatsapp))
                }
            }
        }

    fun back() =
        when {
            state.cropping != null -> model.finishCrop()
            state.open != null -> model.open(null)
            else -> onBack()
        }

    BackHandler(onBack = ::back)
    LaunchedEffect(state.result) {
        val result = state.result ?: return@LaunchedEffect
        model.onResultShown()
        tell(activity.textOf(result))
    }
    StickersScreen(
        state,
        StickerActions(
            picture = { pack, sticker ->
                app.stickers.file(pack.id, sticker.file)?.let {
                    app.thumbs.load("${it.toUri()}", false, TILE_PX)
                }
            },
            onBack = ::back,
            onOpen = model::open,
            onPhotos = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
            onStop = model::stopAdding,
            onAddToWhatsApp = add,
            onRename = model::rename,
            onDeletePack = model::deletePack,
            onCrop = model::openCrop,
            onLook = model::setLook,
            onCropDone = model::finishCrop,
            onRemove = model::removeSticker,
        ),
    )
}

private fun MainActivity.textOf(result: StickerResult) =
    when (result) {
        is StickerResult.Broken ->
            resources.getQuantityString(R.plurals.photos_broken, result.count, result.count)
        StickerResult.Full -> getString(R.string.pack_full)
        StickerResult.NotCut -> getString(R.string.background_stays)
        StickerResult.Failed -> getString(R.string.problem_save)
    }

/** "My stickers", then "My stickers 2". */
private fun MainActivity.newPackName(app: WakitApp): String {
    val first = getString(R.string.my_stickers)
    val taken =
        app.stickers.packs.value
            .map { it.name }
    return (listOf(first) + (2..taken.size + 1).map { "$first $it" }).first { it !in taken }
}

private fun MainActivity.stickersModel(app: WakitApp): StickersViewModel {
    val factory =
        viewModelFactory { initializer { StickersViewModel(app.stickers, createSavedStateHandle(), Dispatchers.IO) } }
    return ViewModelProvider(this, factory)[StickersViewModel::class]
}

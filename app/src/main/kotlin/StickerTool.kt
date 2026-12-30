package com.wakit.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments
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
import com.wakit.app.sticker.MOST_AT_ONCE
import com.wakit.app.sticker.Source
import com.wakit.app.sticker.StickerActions
import com.wakit.app.sticker.StickerResult
import com.wakit.app.sticker.StickersScreen
import com.wakit.app.sticker.StickersViewModel
import com.wakit.app.sticker.addPack
import com.wakit.app.sticker.convertTelegram
import com.wakit.app.sticker.isRefusal
import com.wakit.app.sticker.readSticker
import com.wakit.app.sticker.refusalReason
import com.wakit.app.sticker.telegramName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer

private const val TILE_PX = 256
private const val BIG_PX = 512

/** What a Telegram sticker can be. */
internal val TELEGRAM_KINDS =
    arrayOf(
        "image/webp",
        "image/png",
        "image/gif",
        "video/webm",
        "application/x-tgsticker",
        // a downloaded sticker is often called nothing in particular
        "application/octet-stream",
        "application/gzip",
        "application/x-gzip",
        "application/zip",
    )

/** Connects Stickers with Android: the photo picker, the Telegram files, and WhatsApp. */
@Composable
fun StickerTool(
    app: WakitApp,
    activity: MainActivity,
    say: Say,
    shared: List<Uri>,
    onSharedTaken: () -> Unit,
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
        rememberLauncherForActivityResult(PickMultipleVisualMedia(MOST_AT_ONCE)) { photos ->
            model.import.look(photos, Source.PHOTOS)
        }
    val telegram =
        rememberLauncherForActivityResult(OpenMultipleDocuments()) { files ->
            model.import.look(files, Source.TELEGRAM)
        }
    val whatsApp =
        rememberLauncherForActivityResult(StartActivityForResult()) { answer ->
            when {
                answer.resultCode == Activity.RESULT_OK -> tell(activity.getString(R.string.pack_added), isGood = true)
                answer.data.isRefusal() ->
                    tell(answer.data.refusalReason() ?: activity.getString(R.string.pack_refused))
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
            state.check?.isAdding == true -> model.import.stop()
            state.check != null -> model.import.close()
            state.open != null -> model.open(null)
            else -> onBack()
        }

    BackHandler(onBack = ::back)
    LaunchedEffect(shared) {
        if (shared.isNotEmpty()) {
            model.import.look(shared, Source.TELEGRAM)
            onSharedTaken()
        }
    }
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
            onTelegram = { telegram.launch(TELEGRAM_KINDS) },
            onStop = model.import::stop,
            onAddToWhatsApp = add,
            onRename = model::rename,
            onDeletePack = model::deletePack,
            onCrop = model::openCrop,
            onLook = model::setLook,
            onCropDone = model::finishCrop,
            onRemove = model::removeSticker,
            playing = { pack, sticker ->
                withContext(Dispatchers.IO) {
                    app.stickers.file(pack.id, sticker.file)?.let {
                        readSticker(ImageDecoder.createSource(it), BIG_PX)
                    }
                }
            },
            drawing = { draft ->
                withContext(Dispatchers.IO) {
                    val bytes = draft.ready?.bytes
                    val source =
                        if (bytes == null) {
                            ImageDecoder.createSource(activity.contentResolver, draft.uri)
                        } else {
                            ImageDecoder.createSource(ByteBuffer.wrap(bytes))
                        }
                    readSticker(source, TILE_PX)
                }
            },
            onDelete = model::remove,
            onToggle = model.import::toggle,
            onTarget = model.import::into,
            onAddChosen = { model.import.add { activity.newPackName(app) } },
        ),
    )
}

private fun MainActivity.textOf(result: StickerResult) =
    when (result) {
        StickerResult.TOO_MANY -> getString(R.string.too_many_files, MOST_AT_ONCE)
        StickerResult.NOT_CUT -> getString(R.string.background_stays)
        StickerResult.FAILED -> getString(R.string.problem_save)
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
        viewModelFactory {
            initializer {
                StickersViewModel(
                    app.stickers,
                    createSavedStateHandle(),
                    Dispatchers.IO,
                    contentResolver::telegramName,
                ) { file ->
                    convertTelegram(contentResolver, file, contentResolver.telegramName(file))
                }
            }
        }
    return ViewModelProvider(this, factory)[StickersViewModel::class]
}

package com.wakit.app

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.wakit.app.sticker.LottieSticker
import com.wakit.app.sticker.ReadySticker
import com.wakit.app.sticker.TelegramActions
import com.wakit.app.sticker.TelegramScreen
import com.wakit.app.sticker.TelegramState
import com.wakit.app.sticker.convertTelegram
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.IOException

private val STICKER_KINDS =
    arrayOf("image/webp", "image/png", "image/gif", "video/webm", "application/x-tgsticker")

/** Connects Telegram stickers with Android: the file picker, the gallery, and sharing. */
@Composable
fun TelegramTool(
    app: WakitApp,
    activity: MainActivity,
    say: Say,
    shared: List<Uri>,
    onSharedTaken: () -> Unit,
    onBack: () -> Unit,
) {
    var state by remember { mutableStateOf(TelegramState()) }
    val scope = rememberCoroutineScope()

    fun convert(files: List<Uri>) {
        if (files.isEmpty() || state.isWorking) return
        state = state.copy(isWorking = true)
        scope.launch {
            val done = withContext(Dispatchers.IO) { activity.convertAll(app, files) }
            state =
                TelegramState(
                    ready = state.ready + done.ready,
                    lottie = state.lottie + done.lottie,
                    broken = state.broken + done.broken,
                )
            if (done.ready.isNotEmpty()) say(activity.getString(R.string.telegram_saved), isGood = true)
        }
    }

    val picker = rememberLauncherForActivityResult(OpenMultipleDocuments()) { convert(it) }
    LaunchedEffect(shared) {
        if (shared.isNotEmpty()) {
            convert(shared)
            onSharedTaken()
        }
    }
    TelegramScreen(
        state,
        TelegramActions(
            onBack = onBack,
            onChoose = { picker.launch(STICKER_KINDS) },
            onShare = {
                val send =
                    Intent(Intent.ACTION_SEND_MULTIPLE)
                        .setType("image/webp")
                        .putParcelableArrayListExtra(
                            Intent.EXTRA_STREAM,
                            ArrayList(state.ready.map { it.saved }),
                        ).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (!activity.tryToOpen(Intent.createChooser(send, null))) {
                    scope.launch { say(activity.getString(R.string.telegram_no_share)) }
                }
            },
        ),
    )
}

private class ConvertedAll(
    val ready: List<ReadySticker>,
    val lottie: Int,
    val broken: Int,
)

/** Each file by itself: one broken sticker does not stop the rest. */
private fun MainActivity.convertAll(
    app: WakitApp,
    files: List<Uri>,
): ConvertedAll {
    val ready = mutableListOf<ReadySticker>()
    var lottie = 0
    var broken = 0
    files.forEach { uri ->
        try {
            val made = convertTelegram(contentResolver, uri, nameOf(uri))
            val saved = app.album.add(made.name, "image/webp") { ByteArrayInputStream(made.bytes) }
            ready += ReadySticker(made.name, made.bytes.size, made.isMoving, saved)
        } catch (_: LottieSticker) {
            lottie++
        } catch (_: IOException) {
            broken++
        } catch (_: RuntimeException) {
            // why: a broken file can make Android's picture reader fall in many ways
            broken++
        }
    }
    return ConvertedAll(ready, lottie, broken)
}

private fun MainActivity.nameOf(uri: Uri): String =
    contentResolver
        .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { row -> if (row.moveToFirst()) row.getString(0) else null }
        ?: uri.lastPathSegment.orEmpty()

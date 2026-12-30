package com.wakit.app.sticker

import android.animation.ValueAnimator
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.wakit.app.R
import com.wakit.app.ui.QuietButton
import com.wakit.app.ui.fitInto
import com.wakit.app.ui.theme.Corner
import java.io.IOException

/** A sticker that moves, when it is a moving one. Still when the phone's animations are off. */
@Composable
internal fun StickerPlayer(
    key: Any,
    modifier: Modifier = Modifier,
    load: suspend () -> Drawable?,
) {
    val sticker by produceState<Drawable?>(null, key) { value = load() }
    AndroidView(
        ::ImageView,
        modifier,
        onRelease = { (it.drawable as? AnimatedImageDrawable)?.stop() },
    ) { view ->
        view.setImageDrawable(sticker)
        if (ValueAnimator.areAnimatorsEnabled()) (sticker as? AnimatedImageDrawable)?.start()
    }
}

/** Null when it is broken or gone. */
fun readSticker(
    source: ImageDecoder.Source,
    px: Int,
): Drawable? =
    try {
        ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
            val size = fitInto(info.size, px)
            decoder.setTargetSize(size.width, size.height)
        }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null // no access any more
    }

/** A moving sticker cannot be cropped, but it can be seen and deleted. */
@Composable
internal fun BigSticker(
    pack: Pack,
    sticker: Sticker,
    actions: StickerActions,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) = AlertDialog(
    onDismissRequest = onClose,
    text = {
        StickerPlayer(sticker.file, Modifier.fillMaxWidth().aspectRatio(1f)) { actions.playing(pack, sticker) }
    },
    confirmButton = { QuietButton(stringResource(R.string.close), onClose) },
    dismissButton = { QuietButton(stringResource(R.string.delete_sticker), onDelete, R.drawable.ic_delete) },
    shape = RoundedCornerShape(Corner.sheet),
)

package com.wakit.app.sticker

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.wakit.app.R
import com.wakit.app.ui.Chip
import com.wakit.app.ui.Chips
import com.wakit.app.ui.ChoiceCard
import com.wakit.app.ui.DeleteDialog
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Page
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.SwitchRow
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

/** The sticker takes this part of the height, so the shapes are seen with it. */
private const val STICKER_PART = 0.42f

@get:StringRes
private val Shape.label get() =
    when (this) {
        Shape.WHOLE -> R.string.shape_whole
        Shape.SQUARE -> R.string.shape_square
        Shape.CIRCLE -> R.string.shape_circle
    }

@get:DrawableRes
private val Shape.icon get() =
    when (this) {
        Shape.WHOLE -> R.drawable.ic_image
        Shape.SQUARE -> R.drawable.ic_crop_square
        Shape.CIRCLE -> R.drawable.ic_circle
    }

/** What of the photo is on the sticker. */
@Composable
internal fun CropScreen(
    now: Cropping,
    actions: StickerActions,
) {
    var isAsking by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the open dialog in here
    Page(
        stringResource(R.string.crop),
        onBack = actions.onCropDone,
        bottom = {
            MainButton(R.drawable.ic_check, stringResource(R.string.done), actions.onCropDone)
            SideButton(R.drawable.ic_delete, stringResource(R.string.delete_sticker), { isAsking = true })
        },
    ) { modifier ->
        Column(
            modifier.verticalScroll(rememberScrollState()),
            Arrangement.spacedBy(Space.m),
            Alignment.CenterHorizontally,
        ) {
            CropArea(now, actions.onLook)
            ChoiceCard {
                Text(stringResource(R.string.shape), style = MaterialTheme.typography.titleMedium)
                Chips(
                    Shape.entries.map {
                        Chip(stringResource(it.label), it == now.look.shape, it.icon) {
                            actions.onLook(now.look.copy(shape = it))
                        }
                    },
                )
                if (now.look.shape != Shape.WHOLE) ZoomSlider(now, actions.onLook)
            }
            SwitchRow(
                R.drawable.ic_background_replace,
                stringResource(R.string.remove_background),
                stringResource(if (now.isCutting) R.string.removing_background else R.string.remove_background_about),
                now.look.isCutOut,
                // What stands out has another size than the photo, so it starts in the middle again
                { actions.onLook(Look(now.look.shape, isCutOut = it)) },
                Tone.ROSE,
            ) { if (now.isCutting) LinearProgressIndicator(Modifier.fillMaxWidth()) }
        }
    }
    if (isAsking) {
        DeleteDialog(stringResource(R.string.delete_sticker_title), stringResource(R.string.cannot_be_undone), {
            isAsking = false
            actions.onRemove()
        }) { isAsking = false }
    }
}

@Composable
private fun CropArea(
    now: Cropping,
    onLook: (Look) -> Unit,
) {
    val high = LocalWindowInfo.current.containerDpSize.height * STICKER_PART
    val name = stringResource(R.string.sticker_preview)
    val newest by rememberUpdatedState(now)
    val moves =
        if (now.look.shape == Shape.WHOLE) {
            Modifier // the page scrolls here
        } else {
            Modifier.pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val photo = newest.shown
                    val size = android.util.Size(photo.width, photo.height)
                    onLook(newest.look.moved(pan.x / this.size.width, pan.y / this.size.height, zoom, size))
                }
            }
        }
    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Corner.card),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Canvas(
            Modifier
                .wrapContentWidth()
                .heightIn(max = high)
                .aspectRatio(1f)
                .then(moves)
                .semantics { contentDescription = name },
        ) { drawIntoCanvas { it.nativeCanvas.drawSticker(now.shown, now.look, size.minDimension) } }
    }
}

/** For one finger, and for people who do not see the photo. */
@Composable
private fun ZoomSlider(
    now: Cropping,
    onLook: (Look) -> Unit,
) = Column {
    val name = stringResource(R.string.zoom)
    Text(name, style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.crop_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
    val slider = rememberSliderState(now.look.zoom, trackRange = 1f..MOST_ZOOM)
    slider.value = now.look.zoom
    Slider(
        state = slider,
        onValueChange = {
            val size = android.util.Size(now.shown.width, now.shown.height)
            onLook(now.look.moved(0f, 0f, it / now.look.zoom, size))
        },
        modifier = Modifier.semantics { contentDescription = name },
    )
}

package com.wakit.app.fit

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.ui.Centered
import com.wakit.app.ui.Chip
import com.wakit.app.ui.Chips
import com.wakit.app.ui.ChoiceCard
import com.wakit.app.ui.LateLoading
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Message
import com.wakit.app.ui.Page
import com.wakit.app.ui.QuietButton
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.theme.Corner

/** The page takes this part of the height, so the backgrounds are seen with it. */
private const val PAGE_PART = 0.42f

class FitActions(
    val onBack: () -> Unit = {},
    val onChoose: () -> Unit = {},
    val onBackground: (Back) -> Unit = {},
    val onSend: () -> Unit = {},
    val onSave: () -> Unit = {},
)

@get:StringRes
private val Back.label get() =
    when (this) {
        Back.BLUR -> R.string.back_blur
        Back.OWN_COLOR -> R.string.back_own_color
        Back.WHITE -> R.string.back_white
        Back.BLACK -> R.string.back_black
    }

@get:DrawableRes
private val Back.icon get() =
    when (this) {
        Back.BLUR -> R.drawable.ic_blur_on
        Back.OWN_COLOR -> R.drawable.ic_palette
        Back.WHITE -> R.drawable.ic_light_mode
        Back.BLACK -> R.drawable.ic_dark_mode
    }

@Composable
fun FitScreen(
    state: FitState,
    hasWhatsApp: Boolean,
    actions: FitActions,
) = Page(
    stringResource(R.string.fit_photo),
    onBack = actions.onBack,
    bottom = { FitButtons(state, hasWhatsApp, actions) },
) { modifier ->
    val page = state.page
    when {
        state.stage == FitStage.OPENING ->
            Centered(modifier) { LateLoading(stringResource(R.string.opening_photo)) }
        state.stage == FitStage.READY && page != null -> Ready(page, state, actions, modifier)
        state.stage == FitStage.FAILED -> Message(R.drawable.ic_error, stringResource(R.string.photo_broken), modifier)
        else -> Message(R.drawable.ic_fit_screen, stringResource(R.string.fit_none), modifier)
    }
}

@Composable
private fun Ready(
    page: ImageBitmap,
    state: FitState,
    actions: FitActions,
    modifier: Modifier,
) = Column(modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
    val high = LocalWindowInfo.current.containerDpSize.height * PAGE_PART
    Image(
        page,
        stringResource(R.string.fit_preview),
        Modifier
            .heightIn(max = high)
            .aspectRatio(PAGE.width / PAGE.height.toFloat())
            .clip(RoundedCornerShape(Corner.card)),
    )
    QuietButton(stringResource(R.string.choose_another_photo), actions.onChoose, R.drawable.ic_photo_library)
    ChoiceCard {
        Text(stringResource(R.string.background), style = MaterialTheme.typography.titleMedium)
        Chips(
            Back.entries.map { Chip(stringResource(it.label), it == state.back, it.icon) { actions.onBackground(it) } },
            inOneLine = 2,
        )
    }
}

@Composable
private fun FitButtons(
    state: FitState,
    hasWhatsApp: Boolean,
    actions: FitActions,
) {
    val save = stringResource(R.string.save_to_gallery)
    when {
        state.stage == FitStage.OPENING -> Unit
        state.stage != FitStage.READY ->
            MainButton(R.drawable.ic_photo_library, stringResource(R.string.choose_photo), actions.onChoose)
        hasWhatsApp -> {
            val send = stringResource(R.string.send_to_whatsapp)
            MainButton(R.drawable.ic_send, send, actions.onSend, enabled = !state.isWorking)
            SideButton(R.drawable.ic_download, save, actions.onSave)
        }
        else -> MainButton(R.drawable.ic_download, save, actions.onSave, enabled = !state.isWorking)
    }
}

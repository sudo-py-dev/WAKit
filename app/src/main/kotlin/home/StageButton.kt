package com.wakit.app.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import com.wakit.app.R
import com.wakit.app.split.sendText
import com.wakit.app.ui.BIG_TEXT
import com.wakit.app.ui.ControlShape
import com.wakit.app.ui.IconAndText
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.givesWay
import com.wakit.app.ui.theme.Motion
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Stage
import com.wakit.app.ui.theme.Size as AppSize

/** One button for the whole way: split, stop while it works and fills up, then send. */
@Composable
internal fun StageButtons(
    state: HomeState,
    actions: HomeActions,
) {
    val last = state.last
    val job = last.job
    val hasOther = last.isFresh && !last.isBusy
    val isBig = LocalDensity.current.fontScale >= BIG_TEXT
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.s), Alignment.CenterVertically) {
        val modifier = Modifier.weight(1f)
        when {
            last.isBusy -> {
                val text = stringResource(R.string.stop_at, (last.progress * 100).toInt())
                StageButton(R.drawable.ic_close, text, actions.split.onCancel, modifier) { last.progress }
            }
            job == null || !last.isFresh ->
                StageButton(
                    R.drawable.ic_content_cut,
                    stringResource(R.string.split_video),
                    actions.onSplit,
                    modifier,
                )
            state.hasWhatsApp -> StageButton(R.drawable.ic_send, sendText(job), actions.split.onSend, modifier)
            else ->
                StageButton(
                    R.drawable.ic_download,
                    stringResource(R.string.save_to_gallery),
                    actions.split.onSave,
                    modifier,
                )
        }
        if (hasOther && !isBig) {
            FilledIconButton(
                actions.onSplit,
                Modifier.size(AppSize.mainButton),
                colors = IconButtonDefaults.filledIconButtonColors(Stage.glow, Stage.text),
            ) { Icon(painterResource(R.drawable.ic_video_library), stringResource(R.string.other_video)) }
        }
    }
    // With big text the words need the whole row
    if (hasOther &&
        isBig
    ) {
        SideButton(R.drawable.ic_video_library, stringResource(R.string.other_video), actions.onSplit)
    }
}

/** [made] is null when nothing works. Its words change place softly, and the button itself stays where it is. */
@Composable
private fun StageButton(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    made: (() -> Float)? = null,
) {
    val touch = remember { MutableInteractionSource() }
    val back by animateColorAsState(
        if (made ==
            null
        ) {
            Stage.main
        } else {
            Stage.left
        },
        tween(Motion.SCREEN_MS),
        label = "back",
    )
    Button(
        onClick,
        modifier
            .heightIn(min = AppSize.mainButton)
            .givesWay(touch)
            .clip(ControlShape)
            .drawBehind {
                drawRect(back)
                if (made != null) {
                    val wide = size.width * made()
                    val start = if (layoutDirection == LayoutDirection.Rtl) size.width - wide else 0f
                    drawRect(Stage.made, Offset(start, 0f), Size(wide, size.height))
                }
            },
        shape = ControlShape,
        colors = ButtonDefaults.buttonColors(Color.Transparent, if (made == null) Stage.onMain else Stage.text),
        interactionSource = touch,
    ) {
        AnimatedContent(
            icon to text,
            transitionSpec = {
                (fadeIn(tween(Motion.SCREEN_MS)) + scaleIn(Motion.touch(), SMALLER)) togetherWith
                    fadeOut(tween(Motion.SMALL_MS))
            },
            contentAlignment = Alignment.Center,
            contentKey = { it.first },
            label = "button",
        ) { (sign, words) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconAndText(sign, words, MaterialTheme.typography.titleMedium, AppSize.icon)
            }
        }
    }
}

private const val SMALLER = 0.8f

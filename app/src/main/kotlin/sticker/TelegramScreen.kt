package com.wakit.app.sticker

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Page
import com.wakit.app.ui.RowCard
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

/** One sticker that is ready, and where it was saved. */
class ReadySticker(
    val name: String,
    val bytes: Int,
    val isMoving: Boolean,
    val saved: Uri,
)

data class TelegramState(
    val ready: List<ReadySticker> = emptyList(),
    val isWorking: Boolean = false,
    val lottie: Int = 0,
    val broken: Int = 0,
)

class TelegramActions(
    val onBack: () -> Unit = {},
    val onChoose: () -> Unit = {},
    val onShare: () -> Unit = {},
)

@Composable
fun TelegramScreen(
    state: TelegramState,
    actions: TelegramActions,
) = Page(
    stringResource(R.string.telegram_stickers),
    onBack = actions.onBack,
    bottom = {
        MainButton(
            R.drawable.ic_add_photo_alternate,
            stringResource(if (state.isWorking) R.string.telegram_working else R.string.telegram_choose),
            actions.onChoose,
            enabled = !state.isWorking,
        )
        if (state.ready.isNotEmpty()) {
            SideButton(R.drawable.ic_share, stringResource(R.string.telegram_share), actions.onShare)
        }
    },
) { modifier ->
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.l),
        Arrangement.spacedBy(Space.m),
    ) {
        Text(
            stringResource(R.string.telegram_about),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            stringResource(R.string.telegram_tgs),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (state.ready.isNotEmpty()) {
            Text(
                pluralStringResource(R.plurals.telegram_ready, state.ready.size, state.ready.size),
                style = MaterialTheme.typography.titleMedium,
            )
            state.ready.forEach { sticker ->
                RowCard(
                    if (sticker.isMoving) R.drawable.ic_movie else R.drawable.ic_image,
                    sticker.name,
                    stringResource(
                        if (sticker.isMoving) R.string.telegram_moving else R.string.telegram_still,
                        sticker.bytes / 1024,
                    ),
                    onClick = {},
                    tone = Tone.TEAL,
                    end = R.drawable.ic_check,
                )
            }
            Text(
                stringResource(R.string.telegram_saved),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (state.lottie > 0) {
            Text(
                pluralStringResource(R.plurals.telegram_lottie, state.lottie, state.lottie),
                Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (state.broken > 0) {
            Text(
                pluralStringResource(R.plurals.telegram_broken, state.broken, state.broken),
                Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

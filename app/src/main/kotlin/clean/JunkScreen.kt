package com.wakit.app.clean

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.ui.Chip
import com.wakit.app.ui.Chips
import com.wakit.app.ui.ChoiceCard
import com.wakit.app.ui.Group
import com.wakit.app.ui.Page
import com.wakit.app.ui.ProgressLine
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

@get:DrawableRes
internal val Junk.icon get() =
    when (this) {
        Junk.CARDS -> R.drawable.ic_campaign
        Junk.SCREENSHOTS -> R.drawable.ic_mobile
        Junk.BLURRY -> R.drawable.ic_blur_on
        Junk.STICKERS -> R.drawable.ic_sticky_note_2
    }

internal val Junk.tone get() =
    when (this) {
        Junk.CARDS -> Tone.AMBER
        Junk.SCREENSHOTS -> Tone.BLUE
        Junk.BLURRY -> Tone.TEAL
        Junk.STICKERS -> Tone.ROSE
    }

/** Old files that look like junk, by kind. The person looks through each kind and chooses. */
@Composable
internal fun JunkScreen(
    state: CleanState,
    actions: CleanActions,
    onClose: () -> Unit,
    onShelf: (Shelf) -> Unit,
) = Page(
    stringResource(R.string.old_junk),
    onBack = onClose,
    bottom = {
        // At the bottom, so the rows do not jump when it starts and ends
        if (state.search != null) {
            val text = stringResource(R.string.looking_at_photos, state.search.done, state.search.total)
            ProgressLine(text, state.search, actions.onStopSearch)
        } else if (state.isSearchStopped) {
            SideButton(R.drawable.ic_play_arrow, stringResource(R.string.go_on), { actions.onFindJunk(false) })
        } else {
            SideButton(R.drawable.ic_refresh, stringResource(R.string.scan_again), { actions.onFindJunk(true) })
        }
    },
) { modifier ->
    // While it still counts, the files change all the time
    LaunchedEffect(state.months, state.files.takeIf { !state.isCounting }, state.moving == null) {
        if (!state.isSearchStopped) actions.onFindJunk(false)
    }
    Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
        ChoiceCard {
            Text(stringResource(R.string.older_than), style = MaterialTheme.typography.titleMedium)
            Chips(
                JUNK_MONTHS.map { months ->
                    Chip("%d".format(months), state.months == months) {
                        actions.onMonths(months)
                    }
                },
            )
            Text(stringResource(R.string.junk_is_a_guess), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Group {
            Shelf.entries.filter { it.junk != null }.forEach { shelf ->
                val files = remember(state.files, state.junk, state.before) { state.on(shelf) }
                ShelfRow(shelf, files) { onShelf(shelf) }
            }
        }
    }
}

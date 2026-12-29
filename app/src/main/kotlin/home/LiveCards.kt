package com.wakit.app.home

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.clean.SpaceBar
import com.wakit.app.clean.WhatsAppFile
import com.wakit.app.clean.size
import com.wakit.app.status.Status
import com.wakit.app.ui.IconBadge
import com.wakit.app.ui.Picture
import com.wakit.app.ui.givesWay
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

/** How many pictures lie on the pile. */
private const val PILE = 3

/** Status saver, with the newest statuses that are not saved yet. Without any, it says what it does. */
@Composable
internal fun StatusCard(
    statuses: List<Status>,
    actions: HomeActions,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val waiting = remember(statuses) { statuses.filter { !it.isSaved } }
    val about =
        if (waiting.isEmpty()) {
            stringResource(R.string.status_saver_about)
        } else {
            pluralStringResource(R.plurals.not_saved_yet, waiting.size, waiting.size)
        }
    LiveCard(stringResource(R.string.status_saver), about, modifier, onClick) {
        if (waiting.isEmpty()) {
            IconBadge(R.drawable.ic_photo_library, Tone.ROSE)
        } else {
            waiting.take(PILE).forEachIndexed { place, status ->
                val icon = if (status.isVideo) R.drawable.ic_movie else R.drawable.ic_image
                val edge = RoundedCornerShape(Corner.picture)
                val back = MaterialTheme.colorScheme.surfaceContainer
                Picture(
                    status.link,
                    icon,
                    Modifier.offset(x = Size.peek * place).size(Size.pile).border(Space.hair, back, edge),
                ) { actions.picture(status) }
            }
        }
    }
}

/** Clean up, with the used space of the last look. Without one, it says what it does. */
@Composable
internal fun SpaceOverview(
    files: List<WhatsAppFile>,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val about = if (files.isEmpty()) R.string.clean_up_about else R.string.used_by_whatsapp
    LiveCard(stringResource(R.string.clean_up), stringResource(about), modifier, onClick) {
        if (files.isEmpty()) {
            IconBadge(R.drawable.ic_cleaning_services, Tone.AMBER)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                val total = remember(files) { files.sumOf { it.size } }
                Text(size(total), style = MaterialTheme.typography.titleLarge)
                SpaceBar(files, Size.bar)
            }
        }
    }
}

/** A tool that shows how things are now, not only its name. */
@Composable
private fun LiveCard(
    title: String,
    about: String,
    modifier: Modifier,
    onClick: () -> Unit,
    now: @Composable () -> Unit,
) {
    val touch = remember { MutableInteractionSource() }
    Surface(
        onClick,
        modifier.givesWay(touch),
        shape = RoundedCornerShape(Corner.card),
        color = MaterialTheme.colorScheme.surfaceContainer,
        interactionSource = touch,
    ) {
        Column(Modifier.padding(Space.l), Arrangement.spacedBy(Space.hair)) {
            Box(Modifier.heightIn(min = Size.pile), Alignment.CenterStart) { now() }
            Text(title, Modifier.padding(top = Space.s), style = MaterialTheme.typography.titleMedium)
            Text(
                about,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

package com.wakit.app.deleted

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import com.wakit.app.R
import com.wakit.app.ui.ControlShape
import com.wakit.app.ui.Page
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone

/** As in WhatsApp: the corner at the start is small, because the message came from there. */
private val Bubble =
    RoundedCornerShape(
        topStart = Corner.small,
        topEnd = Corner.card,
        bottomEnd = Corner.card,
        bottomStart = Corner.card,
    )

/** One chat, the newest message at the bottom. It opens at the message [start]. */
@Composable
internal fun ChatPage(
    chat: Chat,
    start: Message?,
    onBack: () -> Unit,
) = Page(
    alone(chat.name),
    onBack = onBack,
    bottom =
        if (chat.messages.none { it.fate?.isSure == false }) {
            null
        } else {
            {
                Text(
                    stringResource(R.string.maybe_about),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        },
) { modifier ->
    val place = rememberLazyListState(chat.messages.indexOfFirst { it.message == start }.coerceAtLeast(0))
    // A few messages start right under the name, and many open at the newest
    LazyColumn(modifier, place, reverseLayout = true, verticalArrangement = Arrangement.Top) {
        itemsIndexed(chat.messages, key = { _, it -> "${it.message}" }) { index, shown ->
            val before = chat.messages.getOrNull(index + 1)?.message
            val isNewDay = before == null || dayOf(before.at) != dayOf(shown.message.at)
            Column(Modifier.fillMaxWidth().padding(vertical = Space.xs)) {
                if (isNewDay) Day(shown.message.at)
                val isNewSender = isNewDay || before.sender != shown.message.sender
                MessageBubble(shown, chat.isGroup && isNewSender)
            }
        }
    }
}

@Composable
private fun Day(at: Long) =
    Box(Modifier.fillMaxWidth().padding(vertical = Space.m), Alignment.Center) {
        Text(
            dayName(at),
            Modifier
                .background(MaterialTheme.colorScheme.surfaceVariant, ControlShape)
                .padding(horizontal = Space.m, vertical = Space.xs)
                .semantics { heading() },
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium,
        )
    }

@Composable
private fun MessageBubble(
    shown: Shown,
    withSender: Boolean,
) = Column(
    Modifier
        .padding(end = Space.xxl)
        .background(MaterialTheme.colorScheme.surfaceContainer, Bubble)
        .padding(horizontal = Space.l, vertical = Space.m),
    Arrangement.spacedBy(Space.xs),
) {
    val (message, fate) = shown
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    if (withSender) Text(alone(message.sender), color = quiet, style = MaterialTheme.typography.titleSmall)
    Written(message.text)
    val time = alone(timeOf(message.at))
    when {
        fate == null -> Text(time, color = quiet, style = MaterialTheme.typography.labelMedium)
        fate.now != null -> {
            Fate(R.drawable.ic_edit, Tone.BLUE.strong, stringResource(R.string.changed_at, time))
            Written(fate.now)
        }
        fate.isSure -> Fate(R.drawable.ic_delete, Tone.ROSE.strong, stringResource(R.string.deleted_at, time))
        else -> Fate(R.drawable.ic_delete, Tone.AMBER.strong, stringResource(R.string.maybe_deleted_at, time))
    }
}

/** It reads in the direction of its own words, and can be copied. */
@Composable
private fun Written(text: String) =
    SelectionContainer {
        Text(text, style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content))
    }

/** What happened to the message, with a sign, so the color is never the only one that says it. */
@Composable
private fun Fate(
    @DrawableRes icon: Int,
    color: Color,
    text: String,
) = Row(horizontalArrangement = Arrangement.spacedBy(Space.xs), verticalAlignment = Alignment.CenterVertically) {
    Icon(painterResource(icon), null, Modifier.size(Size.iconTiny), color)
    Text(text, color = color, style = MaterialTheme.typography.labelMedium)
}

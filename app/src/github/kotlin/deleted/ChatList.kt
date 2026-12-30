package com.wakit.app.deleted

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.wakit.app.R
import com.wakit.app.ui.BIG_TEXT
import com.wakit.app.ui.IconBadge
import com.wakit.app.ui.SearchField
import com.wakit.app.ui.Segment
import com.wakit.app.ui.Segments
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Tone
import com.wakit.app.ui.Message as EmptyMessage

/** What the person looks for in the list of chats. */
data class Looking(
    val withAll: Boolean = false,
    val query: String = "",
)

/** The chats with deleted messages, or all of the last days: nothing is missed when WAKit did not see it. */
@Composable
internal fun ChatList(
    kept: Kept,
    looking: Looking,
    place: LazyListState,
    modifier: Modifier,
    onLook: (Looking) -> Unit,
    onOpen: (Found) -> Unit,
) = Column(modifier, Arrangement.spacedBy(Space.m)) {
    val sides =
        listOf(Segment(false, stringResource(R.string.only_deleted)), Segment(true, stringResource(R.string.all)))
    Segments(sides, looking.withAll) { onLook(looking.copy(withAll = it)) }
    val chats = remember(kept, looking.withAll) { kept.chats(looking.withAll) }
    val found = remember(chats, looking.query) { chats.finding(looking.query) }
    if (chats.isNotEmpty()) SearchField(looking.query) { onLook(looking.copy(query = it)) }
    if (found.isEmpty()) {
        val (icon, text) =
            when {
                chats.isNotEmpty() ->
                    R.drawable.ic_search to stringResource(R.string.nothing_found, alone(looking.query.trim()))
                looking.withAll -> R.drawable.ic_visibility to stringResource(R.string.all_none)
                else -> R.drawable.ic_visibility to stringResource(R.string.deleted_none)
            }
        return@Column EmptyMessage(icon, text, Modifier.fillMaxSize())
    }
    LazyColumn(Modifier.fillMaxSize(), place, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        items(found, key = { it.chat.id }) { ChatRow(it) { onOpen(it) } }
        item {
            Text(
                stringResource(if (looking.withAll) R.string.all_about else R.string.deleted_muted),
                Modifier.padding(Space.l),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ChatRow(
    found: Found,
    onClick: () -> Unit,
) = Surface(
    onClick,
    Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(Corner.card),
    color = MaterialTheme.colorScheme.surfaceContainer,
) {
    val (chat, shown) = found
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val isBigText = LocalDensity.current.fontScale >= BIG_TEXT
    Row(Modifier.padding(Space.l), Arrangement.spacedBy(Space.m), Alignment.CenterVertically) {
        if (!isBigText) NameBadge(chat)
        Column(Modifier.weight(1f), Arrangement.spacedBy(Space.hair)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    alone(chat.name),
                    Modifier.weight(1f),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (!isBigText) When(shown.message.at)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOfNotNull(shown.message.sender.takeIf { chat.isGroup }, shown.message.text)
                        .joinToString(": ", transform = ::alone),
                    Modifier.weight(1f),
                    color = quiet,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 2,
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (chat.deleted > 0) Count(chat.deleted)
            }
            if (isBigText) When(shown.message.at)
        }
    }
}

@Composable
private fun When(at: Long) =
    Text(
        shortWhen(at),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        style = MaterialTheme.typography.labelMedium,
    )

/** How many were deleted. Its color is the one of a deleted message in the chat. */
@Composable
private fun Count(count: Int) {
    val spoken = pluralStringResource(R.plurals.deleted_count, count, count)
    Box(
        Modifier
            .sizeIn(minWidth = Size.icon, minHeight = Size.icon)
            .background(Tone.ROSE.soft, CircleShape)
            .padding(horizontal = Space.s)
            .semantics { contentDescription = spoken },
        Alignment.Center,
    ) {
        Text(
            "$count",
            Modifier.clearAndSetSemantics {},
            color = Tone.ROSE.strong,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** The first letter of a name in a color of its own, so a chat is found with one look. A number gets an icon. */
@Composable
private fun NameBadge(chat: Chat) {
    val tones = Tone.entries - Tone.PLAIN
    val tone = tones[chat.id.hashCode().mod(tones.size)]
    val letter = chat.name.firstOrNull { it.isLetterOrDigit() }?.takeIf { it.isLetter() }
    if (letter == null) return IconBadge(R.drawable.ic_chat, tone)
    Box(Modifier.size(Size.badge).background(tone.soft, CircleShape).clearAndSetSemantics {}, Alignment.Center) {
        Text(letter.uppercase(), color = tone.strong, style = MaterialTheme.typography.titleMedium)
    }
}

package com.wakit.app.deleted

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.ui.ChoiceCard
import com.wakit.app.ui.Segment
import com.wakit.app.ui.Segments
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.Message as EmptyMessage

/** The deleted messages, and all of the last days: nothing is missed when WAKit did not see that one was deleted. */
@Composable
internal fun MessageLists(
    kept: Kept,
    modifier: Modifier,
    startsWithAll: Boolean = false,
) = Column(modifier, Arrangement.spacedBy(Space.m)) {
    var showsAll by rememberSaveable { mutableStateOf(startsWithAll) } // why: Compose keeps the open list in here
    val names =
        listOf(Segment(false, stringResource(R.string.only_deleted)), Segment(true, stringResource(R.string.all)))
    Segments(names, showsAll) { showsAll = it }
    val fates = remember(kept) { kept.deleted.associateBy { it.message } }
    val shown = if (showsAll) kept.all else kept.deleted.map { it.message }
    val about =
        when {
            showsAll -> R.string.all_about
            kept.deleted.any { !it.isSure } -> R.string.maybe_about
            else -> R.string.deleted_muted
        }
    if (shown.isEmpty()) {
        val none = if (showsAll) R.string.all_none else R.string.deleted_none
        EmptyMessage(R.drawable.ic_visibility, stringResource(none), Modifier.fillMaxSize())
    } else {
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Space.m)) {
            item { Text(stringResource(about), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(shown, key = { "$it" }) { MessageCard(it, fates[it], saysDeleted = showsAll) }
        }
    }
}

@Composable
private fun MessageCard(
    message: Message,
    fate: Deleted?,
    saysDeleted: Boolean,
) = ChoiceCard {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Column {
        Text(message.chatName, style = MaterialTheme.typography.titleMedium)
        val flags = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_ALL
        val time = DateUtils.formatDateTime(LocalContext.current, message.at, flags)
        val who = message.sender.takeIf { it != message.chatName }
        Text(
            listOfNotNull(who, time).joinToString(" · ", transform = ::alone),
            color = quiet,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    SelectionContainer { Text(message.text, style = MaterialTheme.typography.bodyLarge) }
    when {
        fate == null -> Unit
        fate.now != null -> Text(stringResource(R.string.changed_to, fate.now), color = quiet)
        !fate.isSure -> Text(stringResource(R.string.maybe_deleted), color = quiet)
        saysDeleted -> Text(stringResource(R.string.only_deleted), color = quiet)
    }
}

/** A name in another direction would jump into the middle of the date. */
private fun alone(text: String) = "\u2068$text\u2069"

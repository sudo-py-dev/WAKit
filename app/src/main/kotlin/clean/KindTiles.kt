package com.wakit.app.clean

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.wakit.app.R
import com.wakit.app.ui.BIG_TEXT
import com.wakit.app.ui.Beside
import com.wakit.app.ui.Group
import com.wakit.app.ui.GroupTitle
import com.wakit.app.ui.IconBadge
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Space

/** The kinds that have files, two in a line. An empty kind would only take room. */
@Composable
internal fun KindTiles(
    state: CleanState,
    onOpen: (Shelf) -> Unit,
) {
    val kinds =
        remember(state.files) {
            Shelf.entries
                .filter { it.kind != null }
                .associateWith(state::on)
                .filterValues { it.isNotEmpty() }
        }
    if (kinds.isEmpty()) return
    val title = stringResource(R.string.by_kind)
    if (LocalDensity.current.fontScale >= BIG_TEXT) {
        return Group(title) { kinds.forEach { (shelf, files) -> ShelfRow(shelf, files) { onOpen(shelf) } } }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        GroupTitle(title)
        kinds.toList().chunked(2).forEach { line ->
            val tiles =
                line.map<_, @Composable (Modifier) -> Unit> { (shelf, files) ->
                    { KindTile(shelf, files, it) { onOpen(shelf) } }
                }
            Beside(*tiles.toTypedArray())
        }
    }
}

@Composable
private fun KindTile(
    shelf: Shelf,
    files: List<WhatsAppFile>,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val count = pluralStringResource(R.plurals.files, files.size, files.size)
    Surface(
        onClick,
        modifier.semantics { stateDescription = count },
        shape = RoundedCornerShape(Corner.card),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(Modifier.padding(Space.m), Arrangement.spacedBy(Space.m), Alignment.CenterVertically) {
            IconBadge(shelf.icon, shelf.tone)
            Column {
                Text(size(files.sumOf { it.size }), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(shelf.title),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

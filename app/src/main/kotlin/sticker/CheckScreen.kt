package com.wakit.app.sticker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.wakit.app.R
import com.wakit.app.ui.CheckMark
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.MenuButton
import com.wakit.app.ui.Page
import com.wakit.app.ui.ProgressLine
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

/** A sticker that stays out is still there to be taken again. */
private const val LEFT_OUT = 0.3f

/** All that was chosen, before anything is in a pack. A tap leaves one out. */
@Composable
internal fun CheckScreen(
    check: Checking,
    packs: List<Pack>,
    actions: StickerActions,
) = Page(
    stringResource(R.string.check_stickers),
    onBack = actions.onBack,
    bottom = { CheckButtons(check, actions) },
) { modifier ->
    var asksWhy by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the open dialog in here
    LazyVerticalGrid(
        GridCells.Adaptive(Size.tile),
        modifier,
        verticalArrangement = Arrangement.spacedBy(Space.s),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        if (check.good.isNotEmpty() || check.work != null) line { TargetPack(check, packs, actions) }
        if (check.broken.isNotEmpty()) line { NotTakenRow(check.broken.size) { asksWhy = true } }
        val target = check.target(packs)
        val batches = check.batches(packs)
        val kinds = check.kinds(packs)
        kinds.forEach { kind ->
            val drafts = check.good.filter { it.isMoving == kind }
            if (drafts.isEmpty()) return@forEach
            val fresh = batches.filter { it.pack == null && it.drafts.first().isMoving == kind }
            val isSplit = batches.count { it.drafts.first().isMoving == kind } > 1
            line {
                val note =
                    when {
                        isSplit -> R.string.kind_too_many
                        fresh.isNotEmpty() && (target != null || kind != kinds.first()) -> R.string.kind_new_pack
                        else -> null
                    }
                KindTitle(kind, drafts.size, note?.let { stringResource(it) })
            }
            items(drafts, key = { it.id }) { DraftTile(it, it.id !in check.leftOut, check.isAdding, actions) }
        }
    }
    if (asksWhy) WhyDialog(check.broken) { asksWhy = false }
}

private fun LazyGridScope.line(content: @Composable () -> Unit) =
    item(span = { GridItemSpan(maxLineSpan) }) { content() }

@Composable
private fun CheckButtons(
    check: Checking,
    actions: StickerActions,
) {
    val work = check.work
    val count = check.chosen.size
    when {
        work != null -> {
            val at = (work.done + 1).coerceAtMost(work.total)
            val text = if (check.isAdding) R.string.adding_sticker else R.string.looking_at_sticker
            ProgressLine(stringResource(text, at, work.total), work, actions.onStop)
        }
        check.good.isEmpty() -> {
            val again = if (check.source == Source.PHOTOS) actions.onPhotos else actions.onTelegram
            MainButton(R.drawable.ic_add_photo_alternate, stringResource(R.string.choose_others), again)
        }
        else ->
            MainButton(
                R.drawable.ic_add,
                pluralStringResource(R.plurals.add_stickers, count, count),
                actions.onAddChosen,
                enabled = count > 0,
            )
    }
}

/** Without a pack there is nothing to choose: they become the first one. */
@Composable
private fun TargetPack(
    check: Checking,
    packs: List<Pack>,
    actions: StickerActions,
) = Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
    val open = packs.filter { it.room > 0 }
    if (open.isNotEmpty()) {
        // With big text the two go under each other by themselves
        FlowRow(
            Modifier.fillMaxWidth(),
            Arrangement.SpaceBetween,
            Arrangement.spacedBy(Space.s),
            Alignment.CenterVertically,
        ) {
            val name = stringResource(R.string.add_to_pack)
            Text(name, style = MaterialTheme.typography.titleMedium)
            val choices = listOf(null to stringResource(R.string.new_pack)) + open.map { it.id to it.name }
            MenuButton(name, choices, check.target(open)?.id, actions.onTarget)
        }
    }
    Text(stringResource(R.string.check_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun DraftTile(
    draft: Draft,
    isIn: Boolean,
    isAdding: Boolean,
    actions: StickerActions,
) {
    val name = stringResource(R.string.sticker_number, draft.id + 1)
    Box(
        Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(Corner.picture))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .toggleable(isIn, enabled = !isAdding, role = Role.Checkbox) { actions.onToggle(draft) }
            .semantics { contentDescription = name },
    ) {
        StickerPlayer(draft.id, Modifier.fillMaxSize().padding(Space.xs).alpha(if (isIn) 1f else LEFT_OUT)) {
            actions.drawing(draft)
        }
        if (isIn) CheckMark(Modifier.align(Alignment.TopEnd))
    }
}

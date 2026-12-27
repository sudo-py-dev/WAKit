package com.wakit.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

class Chip(
    val text: String,
    val isChosen: Boolean,
    @param:DrawableRes val icon: Int? = null,
    val onClick: () -> Unit,
)

/** One choice of a few. All chips are equally wide, and together they fill the line. */
@Composable
fun Chips(
    chips: List<Chip>,
    inOneLine: Int = chips.size,
) {
    val isBigText = LocalDensity.current.fontScale >= BIG_TEXT
    // A chip is less high than its place to press, and that is already room. Big text fills the place
    Column(verticalArrangement = Arrangement.spacedBy(if (isBigText) Space.s else Space.none)) {
        chips.chunked(if (isBigText) (inOneLine / 2).coerceAtLeast(1) else inOneLine).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                line.forEach { OneChip(it, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun OneChip(
    chip: Chip,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val feel = rememberFeel()
    Surface(
        selected = chip.isChosen,
        onClick = {
            if (!chip.isChosen) feel.step()
            chip.onClick()
        },
        modifier = modifier.semantics { role = Role.RadioButton },
        shape = ControlShape,
        color = if (chip.isChosen) colors.secondaryContainer else colors.surfaceVariant,
        contentColor = if (chip.isChosen) colors.onSecondaryContainer else colors.onSurface,
    ) {
        BoxWithConstraints {
            Row(
                Modifier.fillMaxWidth().heightIn(min = Size.choice).padding(Space.s, Space.xs),
                Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally),
                Alignment.CenterVertically,
            ) {
                // In a narrow chip the word is more important than its icon
                if (chip.icon != null &&
                    this@BoxWithConstraints.maxWidth >= Size.choiceWithIcon
                ) {
                    Icon(painterResource(chip.icon), null, Modifier.size(Size.iconSmall))
                }
                Text(chip.text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Things that are set together. */
@Composable
fun ChoiceCard(content: @Composable () -> Unit) =
    Surface(
        shape = RoundedCornerShape(Corner.card),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.fillMaxWidth().padding(Space.l), Arrangement.spacedBy(Space.m)) { content() }
    }

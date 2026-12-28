package com.wakit.app.clean

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import com.wakit.app.R
import com.wakit.app.ui.ControlShape
import com.wakit.app.ui.rememberFeel
import com.wakit.app.ui.theme.Blue
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

private const val YEAR = 12
private const val BAR_ALPHA = 0.18f
private const val CIRCLE_ALPHA = 0.07f

/** How much old junk there is, and how old it has to be. */
@Composable
internal fun JunkCard(
    files: List<WhatsAppFile>,
    months: Int,
    onMonths: (Int) -> Unit,
) = Surface(
    Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(Corner.card),
    color = Color.Transparent,
    contentColor = Blue.text,
) {
    Column(Modifier.background(Brush.linearGradient(listOf(Blue.start, Blue.end))).circle().padding(Space.l)) {
        Text(stringResource(R.string.old_junk_found), style = MaterialTheme.typography.bodyLarge)
        Text(size(files.sumOf { it.size }), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        val count = pluralStringResource(R.plurals.files, files.size, files.size)
        Text(stringResource(R.string.older_than, count, age(months)), style = MaterialTheme.typography.bodyLarge)
        Ages(months, onMonths)
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Icon(painterResource(R.drawable.ic_info), null, Modifier.size(Size.iconSmall))
            Text(stringResource(R.string.junk_is_a_guess), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** One bar with all ages. The chosen one is white. */
@Composable
private fun Ages(
    chosen: Int,
    onMonths: (Int) -> Unit,
) = Row(
    Modifier
        .fillMaxWidth()
        .padding(vertical = Space.l)
        .background(Blue.text.copy(alpha = BAR_ALPHA), RoundedCornerShape(Corner.card))
        .padding(Space.xs),
) {
    val feel = rememberFeel()
    JUNK_MONTHS.forEach { months ->
        val isChosen = months == chosen
        val name = age(months)
        Surface(
            selected = isChosen,
            onClick = {
                if (!isChosen) feel.step()
                onMonths(months)
            },
            modifier =
                Modifier.weight(1f).semantics {
                    role = Role.RadioButton
                    contentDescription = name
                },
            shape = ControlShape,
            color = if (isChosen) Blue.text else Color.Transparent,
            contentColor = if (isChosen) Blue.end else Blue.text,
        ) {
            Box(Modifier.heightIn(min = Size.touchMin).clearAndSetSemantics {}, Alignment.Center) {
                val short =
                    if (months == YEAR) {
                        stringResource(R.string.short_year)
                    } else {
                        stringResource(R.string.short_months, months)
                    }
                Text(short, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun age(months: Int) =
    if (months == YEAR) stringResource(R.string.year) else pluralStringResource(R.plurals.months, months, months)

/** A soft circle behind the end of the first line. */
private fun Modifier.circle() =
    drawBehind {
        val x = if (layoutDirection == LayoutDirection.Rtl) size.width / 8 else size.width * 7 / 8
        drawCircle(Blue.text.copy(alpha = CIRCLE_ALPHA), size.width / 4, Offset(x, size.width / 12))
    }

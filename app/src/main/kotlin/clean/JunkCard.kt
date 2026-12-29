package com.wakit.app.clean

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.ui.Segment
import com.wakit.app.ui.SegmentColors
import com.wakit.app.ui.Segments
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space
import com.wakit.app.ui.theme.Stage

private const val YEAR = 12
private const val BAR_ALPHA = 0.18f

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
    contentColor = Stage.text,
) {
    Column(Modifier.background(Brush.linearGradient(listOf(Stage.glow, Stage.back))).padding(Space.l)) {
        Text(stringResource(R.string.old_junk_found), style = MaterialTheme.typography.bodyLarge)
        Text(size(files.sumOf { it.size }), style = MaterialTheme.typography.displaySmall)
        val count = pluralStringResource(R.plurals.files, files.size, files.size)
        Text(stringResource(R.string.older_than, count, age(months)), style = MaterialTheme.typography.bodyLarge)
        Box(Modifier.padding(vertical = Space.l)) { Ages(months, onMonths) }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            Icon(painterResource(R.drawable.ic_info), null, Modifier.size(Size.iconSmall))
            Text(stringResource(R.string.junk_is_a_guess), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Ages(
    chosen: Int,
    onMonths: (Int) -> Unit,
) = Segments(
    JUNK_MONTHS.map { months ->
        val short =
            if (months == YEAR) stringResource(R.string.short_year) else stringResource(R.string.short_months, months)
        Segment(months, short, age(months))
    },
    chosen,
    SegmentColors(Stage.text.copy(alpha = BAR_ALPHA), Stage.text, Stage.main, Stage.onMain),
    onMonths,
)

@Composable
private fun age(months: Int) =
    if (months == YEAR) stringResource(R.string.year) else pluralStringResource(R.plurals.months, months, months)

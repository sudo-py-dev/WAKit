package com.wakit.app.crash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDirection
import com.wakit.app.R
import com.wakit.app.ui.Beside
import com.wakit.app.ui.ChoiceCard
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Page
import com.wakit.app.ui.SideButton
import com.wakit.app.ui.rememberFeel
import com.wakit.app.ui.theme.Space

/** Says what happened, and shows the whole report before anybody gets it. */
@Composable
fun CrashScreen(
    report: String,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onReport: () -> Boolean,
) {
    var isCopied by rememberSaveable { mutableStateOf(false) } // why: Compose keeps it in here
    var hasNoBrowser by rememberSaveable { mutableStateOf(false) } // why: the same
    val feel = rememberFeel()
    Page(
        stringResource(R.string.crash_title),
        bottom = {
            if (hasNoBrowser) {
                Text(
                    stringResource(R.string.crash_no_browser),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = MaterialTheme.colorScheme.error,
                )
            }
            MainButton(R.drawable.ic_refresh, stringResource(R.string.open_again), onOpen)
            Beside(
                {
                    val icon = if (isCopied) R.drawable.ic_check else R.drawable.ic_copy
                    val text = stringResource(if (isCopied) R.string.copied else R.string.copy)
                    SideButton(icon, text, {
                        onCopy()
                        feel.ended(isGood = true)
                        isCopied = true
                    }, it)
                },
                {
                    val text = stringResource(R.string.report_on_github)
                    SideButton(R.drawable.ic_github, text, { hasNoBrowser = !onReport() }, it)
                },
            )
        },
    ) { modifier ->
        Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.m)) {
            Text(stringResource(R.string.crash_about), color = MaterialTheme.colorScheme.onSurfaceVariant)
            ChoiceCard {
                Text(stringResource(R.string.crash_report), style = MaterialTheme.typography.titleMedium)
                SelectionContainer {
                    val style = MaterialTheme.typography.bodySmall
                    Text(
                        report,
                        style = style.copy(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr),
                    )
                }
            }
        }
    }
}

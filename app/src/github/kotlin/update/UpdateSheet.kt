package com.wakit.app.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import com.wakit.app.BuildConfig
import com.wakit.app.R
import com.wakit.app.ui.AppIcon
import com.wakit.app.ui.Beside
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.QuietButton
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

class UpdateActions(
    val onUpdate: () -> Unit = {},
    val onAllow: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onQuestion: () -> Unit = {},
    val onBrowser: () -> Unit = {},
    val onLater: () -> Unit = {},
    val onIgnore: () -> Unit = {},
)

/** The whole way of an update, in one place. Closing it is "Later". A download is only ended with its button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateSheet(
    release: Release,
    getting: Getting?,
    actions: UpdateActions,
) = ModalBottomSheet(
    onDismissRequest = actions.onLater,
    sheetState =
        rememberBottomSheetState(
            SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    sheetGesturesEnabled = getting == null,
    shape = RoundedCornerShape(topStart = Corner.sheet, topEnd = Corner.sheet),
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    properties =
        ModalBottomSheetProperties(
            shouldDismissOnBackPress = getting == null,
            shouldDismissOnClickOutside = getting == null,
        ),
) {
    Column(
        Modifier.padding(horizontal = Space.xl).padding(bottom = Space.l),
        Arrangement.spacedBy(Space.xl),
    ) {
        Title(release)
        // The buttons stay, also when the news are long
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            if (getting == null || getting is Getting.Loading) News(release.news) else Words(getting)
        }
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.s), Alignment.CenterHorizontally) {
            Buttons(getting, actions)
        }
    }
}

@Composable
private fun Title(release: Release) =
    Row(horizontalArrangement = Arrangement.spacedBy(Space.l), verticalAlignment = Alignment.CenterVertically) {
        AppIcon(Size.thumb)
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text(
                stringResource(R.string.update_wakit),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
            )
            val colors = MaterialTheme.colorScheme
            Surface(
                shape = CircleShape,
                color = colors.secondaryContainer,
                contentColor = colors.onSecondaryContainer,
            ) {
                Text(
                    stringResource(
                        R.string.update_from_to,
                        BuildConfig.VERSION_NAME.substringBefore('-'),
                        release.version,
                    ),
                    Modifier.padding(horizontal = Space.m, vertical = Space.xs),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }

@Composable
private fun News(news: List<String>) =
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Text(
            stringResource(R.string.update_news),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
        news.ifEmpty { listOf(stringResource(R.string.update_no_news)) }.forEach {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                val colors = MaterialTheme.colorScheme
                Surface(shape = CircleShape, color = colors.secondaryContainer, contentColor = colors.primary) {
                    Icon(painterResource(R.drawable.ic_check), null, Modifier.size(Size.icon).padding(Space.xs))
                }
                // The news are in English, also in a Hebrew app, and stay next to the mark
                val side = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextAlign.Right else TextAlign.Left
                val style =
                    MaterialTheme.typography.bodyLarge.copy(textAlign = side, textDirection = TextDirection.Content)
                Text(it, Modifier.weight(1f), style = style)
            }
        }
    }

@Composable
private fun Words(getting: Getting) =
    Text(
        stringResource(
            when (getting) {
                Getting.NotAllowed -> R.string.update_allow
                Getting.Asking -> R.string.update_asking
                else -> R.string.update_did_not_work
            },
        ),
        style = MaterialTheme.typography.bodyLarge,
    )

@Composable
private fun Buttons(
    getting: Getting?,
    actions: UpdateActions,
) = when (getting) {
    null -> {
        MainButton(R.drawable.ic_download, stringResource(R.string.update_now), actions.onUpdate)
        Answers(R.string.ignore to actions.onIgnore, R.string.later to actions.onLater)
    }
    Getting.NotAllowed -> {
        MainButton(R.drawable.ic_open_in_new, stringResource(R.string.update_open_switch), actions.onAllow)
        QuietButton(stringResource(R.string.cancel), actions.onStop)
    }
    is Getting.Loading -> {
        Loading(getting.steps.done)
        QuietButton(stringResource(R.string.stop), actions.onStop)
    }
    Getting.Asking -> {
        MainButton(R.drawable.ic_mobile_arrow_down, stringResource(R.string.update_show_again), actions.onQuestion)
        QuietButton(stringResource(R.string.cancel), actions.onStop)
    }
    Getting.Failed -> {
        MainButton(R.drawable.ic_refresh, stringResource(R.string.try_again), actions.onUpdate)
        Answers(R.string.cancel to actions.onStop, R.string.update_browser to actions.onBrowser)
    }
}

/** Two quiet answers in even halves, below the main one. */
@Composable
private fun Answers(
    first: Pair<Int, () -> Unit>,
    second: Pair<Int, () -> Unit>,
) = Beside(
    { Box(it, Alignment.Center) { QuietButton(stringResource(first.first), first.second) } },
    { Box(it, Alignment.Center) { QuietButton(stringResource(second.first), second.second) } },
)

@Composable
private fun Loading(percent: Int) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Text(stringResource(R.string.update_loading), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.percent, percent),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium,
        )
    }
    LinearProgressIndicator({ percent / 100f }, Modifier.fillMaxWidth().height(Space.s))
}

package com.wakit.app.folder

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.share.WhatsApp
import com.wakit.app.ui.Centered
import com.wakit.app.ui.ChoiceDialog
import com.wakit.app.ui.LateLoading
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Message
import com.wakit.app.ui.Page
import com.wakit.app.ui.QuietButton

private val WhatsApp.shortName get() = if (this == WhatsApp.BUSINESS) R.string.business else R.string.regular

/** What a tool shows before it can see WhatsApp's files. */
@Composable
fun BeforeFiles(
    title: String,
    stage: Stage,
    onBack: () -> Unit,
    onOpenFolder: () -> Unit,
    action: @Composable () -> Unit,
) = when (stage) {
    Stage.NO_FOLDER ->
        Page(
            title,
            onBack = onBack,
            action = action,
            bottom = { MainButton(stringResource(R.string.folder_open), onOpenFolder) },
        ) { Message(R.drawable.ic_folder_open, stringResource(R.string.folder_why), it) }
    else ->
        Page(
            title,
            onBack = onBack,
            action = action,
        ) { Centered(it) { LateLoading(stringResource(R.string.looking)) } }
}

/** Regular or Business. Nothing is shown when there is only one. */
@Composable
fun AppSwitch(
    app: WhatsApp,
    installed: List<WhatsApp>,
    onChoose: (WhatsApp) -> Unit,
) {
    if (installed.size < 2) return
    var isAsking by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the open dialog in here
    QuietButton(stringResource(app.shortName), { isAsking = true })
    if (isAsking) {
        ChoiceDialog(
            title = stringResource(R.string.which_files),
            choices = installed.map { it to stringResource(it.label) },
            chosen = app,
            onChoose = {
                isAsking = false
                onChoose(it)
            },
            onClose = { isAsking = false },
        )
    }
}

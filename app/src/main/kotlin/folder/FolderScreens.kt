package com.wakit.app.folder

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wakit.app.R
import com.wakit.app.share.WhatsApp
import com.wakit.app.ui.Centered
import com.wakit.app.ui.LateLoading
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.MenuButton
import com.wakit.app.ui.Message
import com.wakit.app.ui.Page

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
            bottom = { MainButton(R.drawable.ic_folder_open, stringResource(R.string.folder_open), onOpenFolder) },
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
    val names = installed.map { it to stringResource(it.shortName) }
    MenuButton(stringResource(R.string.which_files), names, app, onChoose, R.drawable.ic_swap_horiz)
}

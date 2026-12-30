package com.wakit.app.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.wakit.app.BuildConfig
import com.wakit.app.R
import com.wakit.app.share.WhatsApp
import com.wakit.app.split.LengthDialog
import com.wakit.app.split.Quality
import com.wakit.app.ui.ChoiceDialog
import com.wakit.app.ui.Group
import com.wakit.app.ui.Page
import com.wakit.app.ui.SwitchRow
import com.wakit.app.ui.theme.Appearance
import com.wakit.app.ui.theme.Space

/** What a person can change. A screen gets these, and never the store. */
class SettingsActions(
    val onAppearance: (Appearance) -> Unit = {},
    val onLanguage: (String) -> Unit = {},
    val onPartSeconds: (Int) -> Unit = {},
    val onQuality: (Quality) -> Unit = {},
    val onSendWith: (WhatsApp?) -> Unit = {},
    val onJunkVideos: (Boolean) -> Unit = {},
    /** Null when the first screen of the phone takes no widgets from an app. */
    val onWidget: (() -> Unit)? = null,
)

private enum class Open { THEME, LANGUAGE, LENGTH, QUALITY, SEND_WITH }

@Composable
fun SettingsScreen(
    settings: Settings,
    language: String,
    actions: SettingsActions,
    onBack: () -> Unit,
    onFeedback: () -> Unit,
    onAbout: () -> Unit,
    updates: @Composable () -> Unit = {},
) {
    var open by rememberSaveable { mutableStateOf<Open?>(null) } // why: Compose keeps what is open in here
    Page(stringResource(R.string.settings), onBack = onBack) { modifier ->
        Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.l)) {
            Group(stringResource(R.string.appearance)) {
                SettingsRow(
                    R.drawable.ic_contrast,
                    stringResource(R.string.theme),
                    stringResource(settings.appearance.label),
                ) {
                    open = Open.THEME
                }
                SettingsRow(R.drawable.ic_language, stringResource(R.string.language), nameOf(language)) {
                    open = Open.LANGUAGE
                }
            }
            Group(stringResource(R.string.whatsapp)) {
                val length = stringResource(R.string.seconds, settings.partSeconds)
                SettingsRow(R.drawable.ic_timer, stringResource(R.string.part_length), length) { open = Open.LENGTH }
                SettingsRow(
                    R.drawable.ic_high_quality,
                    stringResource(R.string.quality),
                    stringResource(settings.quality.label),
                ) {
                    open = Open.QUALITY
                }
                SettingsRow(
                    R.drawable.ic_chat,
                    stringResource(R.string.send_with),
                    stringResource(sendWithLabel(settings.sendWith)),
                ) {
                    open = Open.SEND_WITH
                }
            }
            Group(stringResource(R.string.cleaning)) {
                SwitchRow(
                    R.drawable.ic_movie,
                    stringResource(R.string.look_at_videos),
                    stringResource(R.string.look_at_videos_about),
                    settings.junkVideos,
                    actions.onJunkVideos,
                    isInGroup = true,
                )
            }
            if (actions.onWidget != null) {
                Group(stringResource(R.string.home_screen)) {
                    SettingsRow(
                        R.drawable.ic_photo_library,
                        stringResource(R.string.add_status_widget),
                        end = R.drawable.ic_add,
                        onClick = actions.onWidget,
                    )
                }
            }
            updates()
            Group(stringResource(R.string.support)) {
                SettingsRow(
                    R.drawable.ic_feedback,
                    stringResource(R.string.send_feedback),
                    end = R.drawable.ic_open_in_new,
                    onClick = onFeedback,
                )
                SettingsRow(
                    R.drawable.ic_info,
                    stringResource(R.string.about),
                    BuildConfig.VERSION_NAME,
                    onClick = onAbout,
                )
            }
        }
    }
    OpenDialog(open, settings, language, actions) { open = null }
}

@Composable
private fun OpenDialog(
    open: Open?,
    settings: Settings,
    language: String,
    actions: SettingsActions,
    onClose: () -> Unit,
) {
    fun <T> closing(choose: (T) -> Unit): (T) -> Unit =
        {
            onClose()
            choose(it)
        }
    when (open) {
        null -> Unit
        Open.THEME -> {
            val names = Appearance.entries.map { it to stringResource(it.label) }
            ChoiceDialog(
                stringResource(R.string.theme),
                names,
                settings.appearance,
                closing(actions.onAppearance),
                onClose,
            )
        }
        Open.LANGUAGE -> {
            val names = (listOf("") + languages).map { it to nameOf(it) }
            ChoiceDialog(stringResource(R.string.language), names, language, closing(actions.onLanguage), onClose)
        }
        Open.LENGTH -> LengthDialog(settings.partSeconds, closing(actions.onPartSeconds), onClose)
        Open.QUALITY -> QualityDialog(settings.quality, closing(actions.onQuality), onClose)
        Open.SEND_WITH -> {
            val names = (listOf(null) + WhatsApp.entries).map { it to stringResource(sendWithLabel(it)) }
            ChoiceDialog(
                stringResource(R.string.send_with),
                names,
                settings.sendWith,
                closing(actions.onSendWith),
                onClose,
            )
        }
    }
}

@Composable
fun QualityDialog(
    chosen: Quality,
    onChoose: (Quality) -> Unit,
    onClose: () -> Unit,
) = ChoiceDialog(
    stringResource(R.string.quality),
    Quality.entries.map { it to stringResource(it.label) },
    chosen,
    onChoose,
    onClose,
)

@Composable
private fun nameOf(language: String) =
    if (language.isEmpty()) stringResource(R.string.same_as_phone) else languageName(language)

@StringRes
private fun sendWithLabel(app: WhatsApp?) = app?.label ?: R.string.ask_each_time

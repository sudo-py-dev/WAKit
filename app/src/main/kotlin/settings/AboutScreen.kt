package com.wakit.app.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.wakit.app.BuildConfig
import com.wakit.app.R
import com.wakit.app.ui.Page
import com.wakit.app.ui.theme.Corner
import com.wakit.app.ui.theme.Size
import com.wakit.app.ui.theme.Space

const val REPOSITORY = "https://github.com/sudo-py-dev/WAKit"

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onLink: (String) -> Unit,
) = Page(stringResource(R.string.about), onBack = onBack) { modifier ->
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.l)) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = Space.l),
            Arrangement.spacedBy(Space.s),
            Alignment.CenterHorizontally,
        ) {
            Logo()
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.version, BuildConfig.VERSION_NAME),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(stringResource(R.string.about_app), textAlign = TextAlign.Center)
        }
        SettingsGroup(stringResource(R.string.project)) {
            SettingsRow(
                R.drawable.ic_github,
                stringResource(R.string.source_code),
                "GitHub",
                R.drawable.ic_open_in_new,
            ) {
                onLink(REPOSITORY)
            }
            SettingsRow(R.drawable.ic_gavel, stringResource(R.string.license), "MIT", R.drawable.ic_open_in_new) {
                onLink("$REPOSITORY/blob/main/LICENSE")
            }
            SettingsRow(
                R.drawable.ic_description,
                stringResource(R.string.made_with),
                end = R.drawable.ic_open_in_new,
            ) { onLink("$REPOSITORY/blob/main/NOTICE.md") }
            SettingsRow(
                R.drawable.ic_privacy_tip,
                stringResource(R.string.privacy),
                stringResource(R.string.privacy_text),
                R.drawable.ic_open_in_new,
            ) { onLink("$REPOSITORY#privacy") }
        }
    }
}

/** The launcher icon. Its drawing is made for a mask, so only the middle two thirds are shown. */
@Composable
private fun Logo() =
    Box(
        Modifier.size(Size.logo).clip(RoundedCornerShape(Corner.sheet)).background(colorResource(R.color.icon)),
        Alignment.Center,
    ) {
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(Size.logo * 1.5f))
    }

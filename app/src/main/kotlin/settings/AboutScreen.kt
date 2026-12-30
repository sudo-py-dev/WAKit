package com.wakit.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.wakit.app.BuildConfig
import com.wakit.app.R
import com.wakit.app.ui.AppIcon
import com.wakit.app.ui.Group
import com.wakit.app.ui.Page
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
            AppIcon(Size.logo)
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.version, BuildConfig.VERSION_NAME),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(stringResource(R.string.about_app), textAlign = TextAlign.Center)
        }
        Group(stringResource(R.string.project)) {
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

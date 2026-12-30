package com.wakit.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Tools that Google Play may not have. */
val extraTools: List<@Composable (Modifier, open: () -> Unit) -> Unit> = emptyList()

@Composable
@Suppress("UNUSED_PARAMETER") // the GitHub app needs them
fun ExtraTool(
    activity: MainActivity,
    say: Say,
    onBack: () -> Unit,
) = Unit

/** Only for the tools above. */
@Composable
fun ExtraSettings() = Unit

/** Google Play updates the app itself. */
@Composable
@Suppress("UNUSED_PARAMETER") // the same
fun UpdateNotice(onLink: (String) -> Unit) = Unit

@Composable
@Suppress("UNUSED_PARAMETER") // the same
fun UpdateSettings(onLink: (String) -> Unit) = Unit

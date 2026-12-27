package com.wakit.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wakit.app.update.UpdateDialog
import com.wakit.app.update.UpdateRows
import com.wakit.app.update.Updates
import com.wakit.app.update.download

/** A question over the first screen, only when a new version is there. */
@Composable
fun UpdateNotice(onLink: (String) -> Unit) {
    val updates = rememberUpdates()
    val state by updates.state.collectAsStateWithLifecycle()
    LaunchedEffect(updates) { updates.lookIfDue() }
    val newer = state.newer
    if (newer != null && state.isOn && !state.isHidden) {
        UpdateDialog(newer, updates::ignore, updates::later) {
            updates.later()
            onLink(newer.download)
        }
    }
}

@Composable
fun UpdateSettings(onLink: (String) -> Unit) {
    val updates = rememberUpdates()
    val state by updates.state.collectAsStateWithLifecycle()
    UpdateRows(state, updates::turn, updates::look) { onLink(it.download) }
}

@Composable
private fun rememberUpdates(): Updates {
    val context = LocalContext.current
    return remember(context) { Updates.of(context) }
}

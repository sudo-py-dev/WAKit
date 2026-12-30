package com.wakit.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wakit.app.deleted.DeletedActions
import com.wakit.app.deleted.DeletedScreen
import com.wakit.app.deleted.MessageAccess
import com.wakit.app.deleted.MessageStore
import com.wakit.app.secure.AppLock
import com.wakit.app.secure.HiddenInRecents
import com.wakit.app.secure.LockGate
import com.wakit.app.ui.ToolButton
import com.wakit.app.ui.theme.Tone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Tools that Google Play may not have. */
val extraTools: List<@Composable (Modifier, open: () -> Unit) -> Unit> =
    listOf { modifier, open ->
        val about = stringResource(if (isReading()) R.string.deleted_on else R.string.deleted_off)
        ToolButton(
            R.drawable.ic_visibility,
            stringResource(R.string.deleted_messages),
            about,
            Tone.AMBER,
            modifier,
            open,
        )
    }

/** Android's own switch. It is looked at again each time the app comes back. */
@Composable
private fun isReading(): Boolean {
    val context = LocalContext.current
    var isOn by remember { mutableStateOf(MessageAccess.isOn(context)) } // why: Android does not tell when it changes
    LifecycleResumeEffect(context) {
        isOn = MessageAccess.isOn(context)
        onPauseOrDispose {}
    }
    return isOn
}

/** Open for all screens at once, so turning the phone does not lock it. */
private val messagesLock = AppLock()

/** Behind the lock, when the person turned it on in Settings. */
@Composable
fun ExtraTool(
    activity: MainActivity,
    say: Say,
    onBack: () -> Unit,
) {
    val settings by (activity.application as WakitApp).settings.state.collectAsStateWithLifecycle()
    if (!settings.lockMessages) return DeletedTool(activity, say, onBack)
    HiddenInRecents(activity)
    LockGate(messagesLock, stringResource(R.string.deleted_messages), onBack) { DeletedTool(activity, say, onBack) }
}

/** Connects Deleted messages with Android: the switch for notifications, and the messages that are kept. */
@Composable
private fun DeletedTool(
    activity: MainActivity,
    say: Say,
    onBack: () -> Unit,
) {
    val store = remember { MessageStore.of(activity) }
    val kept by store.kept.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val isOn = isReading()

    fun openSettings(intent: Intent) {
        if (!activity.tryToOpen(intent)) scope.launch { say(activity.getString(R.string.no_settings)) }
    }

    fun openSwitch() {
        try {
            activity.startActivity(MessageAccess.ownSwitch(activity))
        } catch (_: ActivityNotFoundException) {
            openSettings(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
    }

    BackHandler(onBack = onBack)
    LaunchedEffect(isOn) {
        if (isOn) MessageAccess.connect(activity)
    }
    WhileShown(isShown = true) { scope.launch(Dispatchers.IO) { store.look() } }
    DeletedScreen(
        isOn,
        kept,
        DeletedActions(
            onBack = onBack,
            onSwitch = ::openSwitch,
            onAppPage = {
                val page = "package:${activity.packageName}".toUri()
                openSettings(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, page))
            },
            onDeleteAll = { scope.launch(Dispatchers.IO) { store.clear() } },
        ),
    )
}

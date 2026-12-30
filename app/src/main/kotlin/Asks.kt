package com.wakit.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.wakit.app.share.WhatsApp
import com.wakit.app.share.installedWhatsApps
import com.wakit.app.ui.ChoiceDialog
import kotlinx.coroutines.launch

fun MainActivity.isAllowed(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/** Asks once for the messages at the end of long work. A "no" is a normal answer: the work goes on without them. */
@Composable
fun rememberAskToNotify(activity: MainActivity): () -> Unit {
    val ask = rememberLauncherForActivityResult(RequestPermission()) {}
    return {
        if (Build.VERSION.SDK_INT >= 33 && !activity.isAllowed(Manifest.permission.POST_NOTIFICATIONS)) {
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

/** Saves at once. Only Android 9 asks first, and a "no" gets a message. */
@Composable
fun rememberSave(
    activity: MainActivity,
    say: Say,
    save: () -> Unit,
): () -> Unit {
    val scope = rememberCoroutineScope()
    val permission = Manifest.permission.WRITE_EXTERNAL_STORAGE
    val ask =
        rememberLauncherForActivityResult(RequestPermission()) { allowed ->
            if (allowed) save() else scope.launch { say(activity.getString(R.string.problem_permission)) }
        }
    return { if (Build.VERSION.SDK_INT < 29 && !activity.isAllowed(permission)) ask.launch(permission) else save() }
}

/** The WhatsApp to send with. It asks only when there are two and none was chosen before. */
@Composable
fun rememberWithWhatsApp(
    app: WakitApp,
    activity: MainActivity,
    onChosen: (WhatsApp) -> Unit,
): () -> Unit {
    var isAsking by rememberSaveable { mutableStateOf(false) } // why: Compose keeps the open dialog in here
    val installed = installedWhatsApps(activity)
    if (isAsking) {
        ChoiceDialog(
            title = stringResource(R.string.which_whatsapp),
            choices = installed.map { it to stringResource(it.label) },
            chosen = null,
            onChoose = {
                isAsking = false
                app.settings.setSendWith(it)
                onChosen(it)
            },
            onClose = { isAsking = false },
            about = stringResource(R.string.remembered),
        )
    }
    return {
        val usual = app.settings.state.value.sendWith
        when {
            usual in installed && usual != null -> onChosen(usual)
            installed.size > 1 -> isAsking = true
            else -> onChosen(installed.firstOrNull() ?: WhatsApp.REGULAR)
        }
    }
}

package com.wakit.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wakit.app.secure.hasPhoneLock
import com.wakit.app.secure.rememberUnlock
import com.wakit.app.ui.Group
import com.wakit.app.ui.SwitchRow

/** The lock of Deleted messages. To turn it off needs the finger too, or it would protect nothing. */
@Composable
fun ExtraSettings() {
    val context = LocalContext.current
    val store = (context.applicationContext as WakitApp).settings
    val settings by store.state.collectAsStateWithLifecycle()
    var canLock by remember { mutableStateOf(hasPhoneLock(context)) } // why: it is changed in Android's settings
    LifecycleResumeEffect(context) {
        canLock = hasPhoneLock(context)
        onPauseOrDispose {}
    }
    val turn = rememberUnlock(stringResource(R.string.lock_messages)) { store.setLockMessages(!settings.lockMessages) }
    LockRow(settings.lockMessages, canLock) {
        if (canLock || settings.lockMessages) return@LockRow turn()
        try {
            context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            // the row says already what is missing
        }
    }
}

@Composable
internal fun LockRow(
    isOn: Boolean,
    canLock: Boolean,
    onTurn: () -> Unit,
) = Group(stringResource(R.string.deleted_messages)) {
    SwitchRow(
        R.drawable.ic_lock,
        stringResource(R.string.lock_messages),
        stringResource(if (canLock) R.string.lock_messages_about else R.string.lock_needs_phone_lock),
        isOn,
        { onTurn() },
        isInGroup = true,
    )
}

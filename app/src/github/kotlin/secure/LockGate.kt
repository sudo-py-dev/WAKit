package com.wakit.app.secure

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.biometric.AuthenticationRequest.Biometric.Fallback
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleStartEffect
import com.wakit.app.R
import com.wakit.app.ui.MainButton
import com.wakit.app.ui.Message
import com.wakit.app.ui.Page

/** Shows [content] only when it is open. What the person typed is kept, and nothing of it is drawn or read aloud. */
@Composable
fun LockGate(
    lock: AppLock,
    title: String,
    onBack: () -> Unit,
    onAsk: () -> Unit = rememberUnlock(title, lock::opened),
    content: @Composable () -> Unit,
) {
    val now = remember(lock) { lock.apply { back() } } // or it is drawn open once, when somebody comes back later
    val kept = rememberSaveableStateHolder()
    LifecycleStartEffect(lock) {
        lock.back()
        onStopOrDispose { lock.left() }
    }
    if (now.isOpen) return kept.SaveableStateProvider(title, content)
    LaunchedEffect(Unit) { onAsk() }
    BackHandler(onBack = onBack)
    Page(
        title,
        onBack = onBack,
        bottom = { MainButton(R.drawable.ic_lock, stringResource(R.string.unlock), onAsk) },
    ) { Message(R.drawable.ic_lock, stringResource(R.string.messages_locked), it) }
}

/** Finger, face, or the PIN of the phone. A cancel is no error: the button is still there. */
@Composable
fun rememberUnlock(
    title: String,
    onOpened: () -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberAuthenticationLauncher { if (it.isSuccess()) onOpened() }
    val request = biometricRequest(title, Fallback.DeviceCredential) {}
    // The phone's own lock was taken away, which needs its PIN: nobody must lose their messages over it
    return { if (hasPhoneLock(context)) launcher.launch(request) else onOpened() }
}

/** Without it this lock cannot be turned on. */
fun hasPhoneLock(context: Context) = context.getSystemService(KeyguardManager::class.java).isDeviceSecure

/** While it is shown, the small picture among the recent apps is empty. Before Android 13 screenshots are off too. */
@Composable
fun HiddenInRecents(activity: Activity) =
    DisposableEffect(activity) {
        activity.hideInRecents(true)
        onDispose { activity.hideInRecents(false) }
    }

private fun Activity.hideInRecents(isHidden: Boolean) {
    if (Build.VERSION.SDK_INT >= 33) return setRecentsScreenshotEnabled(!isHidden)
    val secure = WindowManager.LayoutParams.FLAG_SECURE
    window.setFlags(if (isHidden) secure else 0, secure)
}

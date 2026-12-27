package com.wakit.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.wakit.app.clean.CleanViewModel
import com.wakit.app.folder.FolderAccess
import com.wakit.app.share.WhatsApp
import com.wakit.app.split.SplitViewModel
import com.wakit.app.status.StatusViewModel
import com.wakit.app.ui.Feel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** What the tools remember while the app is open. */
class Models(
    val split: SplitViewModel,
    val status: StatusViewModel,
    val clean: CleanViewModel,
)

/** Shows one message at a time, and the finger feels it. The new one replaces the old one. */
class Say(
    private val snackbar: SnackbarHostState,
    private val feel: Feel,
) {
    /** True when the person pressed [button]. Most messages say what did not work. */
    suspend operator fun invoke(
        text: String,
        button: String? = null,
        isGood: Boolean = false,
    ): Boolean {
        feel.ended(isGood)
        snackbar.currentSnackbarData?.dismiss()
        val length = if (button == null) SnackbarDuration.Short else SnackbarDuration.Long
        return snackbar.showSnackbar(text, button, duration = length) == SnackbarResult.ActionPerformed
    }
}

/** Looks each time the screen comes back, because WhatsApp changes its files all the time. */
@Composable
fun WhileShown(
    isShown: Boolean,
    look: () -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(isShown) { if (isShown) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { look() } }
}

/** Android's folder picker, already at WhatsApp's folder. */
@Composable
fun rememberFolderPicker(
    folders: FolderAccess,
    activity: MainActivity,
    say: Say,
    onReady: () -> Unit,
): (WhatsApp) -> Unit {
    // why: Android can close the app behind the picker, and the answer must still belong to the right WhatsApp
    var asked by rememberSaveable { mutableStateOf(WhatsApp.REGULAR) }
    val scope = rememberCoroutineScope()
    val picker =
        rememberLauncherForActivityResult(OpenDocumentTree()) { chosen: Uri? ->
            if (chosen != null) {
                scope.launch {
                    val isRight = withContext(Dispatchers.IO) { folders.accept(chosen, asked) }
                    if (isRight) onReady() else say(activity.getString(R.string.folder_wrong))
                }
            }
        }
    return { app ->
        asked = app
        try {
            picker.launch(FolderAccess.startFor(app))
        } catch (_: ActivityNotFoundException) {
            scope.launch { say(activity.getString(R.string.folder_no_picker)) }
        }
    }
}

/** A link that only the app it is sent to can read. */
fun MainActivity.linkTo(file: File): Uri = FileProvider.getUriForFile(this, "$packageName.files", file)

/** False when no app took it, or the file is gone. */
fun MainActivity.tryToOpen(intent: Intent): Boolean =
    try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

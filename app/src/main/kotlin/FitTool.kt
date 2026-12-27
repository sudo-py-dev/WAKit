package com.wakit.app

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.wakit.app.fit.FitActions
import com.wakit.app.fit.FitResult
import com.wakit.app.fit.FitScreen
import com.wakit.app.fit.FitStage
import com.wakit.app.fit.FitStore
import com.wakit.app.fit.FitViewModel
import com.wakit.app.share.installedWhatsApps
import com.wakit.app.share.sendMedia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Connects Fit photo with Android: the photo picker, WhatsApp, and the gallery. */
@Composable
fun FitTool(
    app: WakitApp,
    activity: MainActivity,
    say: Say,
    onBack: () -> Unit,
) {
    val model = remember { activity.fitModel(app) }
    val state by model.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri -> if (uri != null) model.open(uri) }
    val send = rememberWithWhatsApp(app, activity, model::prepare)
    val save = rememberSave(activity, say, model::save)
    var hasAsked by rememberSaveable { mutableStateOf(false) } // why: the picker opens by itself only once

    fun choose() = picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))

    fun close() {
        model.close()
        onBack()
    }

    BackHandler(onBack = ::close)
    LaunchedEffect(Unit) {
        if (!hasAsked && state.stage == FitStage.EMPTY) choose()
        hasAsked = true
    }
    LaunchedEffect(state.result) {
        val result = state.result ?: return@LaunchedEffect
        model.onResultShown()
        val message =
            when (result) {
                is FitResult.ToSend -> {
                    val intent = sendMedia(listOf(activity.linkTo(result.file)), "image/jpeg", result.with)
                    if (activity.tryToOpen(intent)) null else R.string.no_whatsapp
                }
                FitResult.Saved -> R.string.photo_saved
                FitResult.Failed -> R.string.problem_save
            }
        if (message != null) scope.launch { say(activity.getString(message), isGood = result == FitResult.Saved) }
    }
    val actions = FitActions(::close, ::choose, model::setBack, send, save)
    FitScreen(state, installedWhatsApps(activity).isNotEmpty(), actions)
}

private fun MainActivity.fitModel(app: WakitApp): FitViewModel {
    val factory =
        viewModelFactory {
            initializer {
                val store = FitStore(app.filesDir.resolve("fit"), app.contentResolver)
                FitViewModel(store, app.album, createSavedStateHandle(), Dispatchers.IO)
            }
        }
    return ViewModelProvider(this, factory)[FitViewModel::class]
}

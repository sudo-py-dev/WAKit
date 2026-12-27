package com.wakit.app.fit

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wakit.app.share.Album
import com.wakit.app.share.WhatsApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val BACK = "back"

enum class FitStage { EMPTY, OPENING, FAILED, READY }

sealed interface FitResult {
    data class ToSend(
        val file: File,
        val with: WhatsApp,
    ) : FitResult

    data object Saved : FitResult

    data object Failed : FitResult
}

/** [page] is exactly what will be sent. */
data class FitState(
    val stage: FitStage = FitStage.EMPTY,
    val back: Back = Back.BLUR,
    val page: ImageBitmap? = null,
    val isWorking: Boolean = false,
    val result: FitResult? = null,
)

class FitViewModel(
    private val store: FitStore,
    private val album: Album,
    private val saved: SavedStateHandle,
    private val io: CoroutineDispatcher,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val _state = MutableStateFlow(FitState(back = saved.get<String>(BACK)?.let(Back::valueOf) ?: Back.BLUR))
    val state = _state.asStateFlow()

    private var photo: Bitmap? = null // why: a new photo takes its place
    private var page: Bitmap? = null // why: drawn again for each background
    private var drawing: Job? = null // why: a new press stops the one before

    init {
        if (store.hasPhoto) open { store.read() }
    }

    fun open(uri: Uri) = open { store.keep(uri) }

    private fun open(read: () -> Bitmap) {
        _state.update { it.copy(stage = FitStage.OPENING) }
        draw(FitStage.FAILED) { read().also { photo = it } }
    }

    fun setBack(back: Back) {
        val shown = photo ?: return
        saved[BACK] = back.name
        _state.update { it.copy(back = back) }
        draw(FitStage.READY) { shown }
    }

    private fun draw(
        ifBroken: FitStage,
        read: () -> Bitmap,
    ) {
        drawing?.cancel()
        drawing =
            viewModelScope.launch {
                try {
                    val back = _state.value.back
                    val drawn = withContext(io) { drawPage(read(), back) }
                    page = drawn
                    _state.update { it.copy(stage = FitStage.READY, page = drawn.asImageBitmap()) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    // why: a strange or huge photo may not close the app
                    _state.update { it.copy(stage = ifBroken) }
                }
            }
    }

    fun prepare(with: WhatsApp) = work { FitResult.ToSend(it, with) }

    fun save() =
        work {
            album.add(it.name, "image/jpeg", it::inputStream)
            FitResult.Saved
        }

    /** Pressed twice, it works once. */
    private fun work(use: (File) -> FitResult) {
        if (_state.value.isWorking) return
        _state.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            drawing?.join()
            val drawn = page
            val result =
                try {
                    if (drawn == null) FitResult.Failed else withContext(io) { use(store.write(drawn, nameNow())) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    // why: a full phone, or a gallery that says no. The photo is still here
                    FitResult.Failed
                }
            _state.update { it.copy(isWorking = false, result = result) }
        }
    }

    private fun nameNow() = "photo-${now()}.jpg"

    fun onResultShown() = _state.update { it.copy(result = null) }

    fun close() {
        drawing?.cancel()
        photo = null
        page = null
        _state.update { FitState(back = it.back) }
        viewModelScope.launch(io) { store.clear() }
    }
}

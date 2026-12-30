package com.wakit.app.split

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wakit.app.settings.Settings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface Opening {
    data object Done : Opening

    data object Now : Opening

    data class Failed(
        val problem: Problem,
    ) : Opening
}

/** Opens the video that the person chose, with the settings of now. The splitting itself belongs to [Splitter]. */
class SplitViewModel(
    private val read: suspend (Uri) -> Video,
    private val restored: Job,
    private val splitter: Splitter,
    private val settings: StateFlow<Settings>,
) : ViewModel() {
    private val _opening = MutableStateFlow<Opening>(Opening.Done)
    val opening = _opening.asStateFlow()

    private var current: Job? = null // why: a second video stops the first one

    /** [cutsNow]: the parts are made at once. Another length or quality can still be chosen, and makes them again. */
    fun open(
        uri: Uri,
        cutsNow: Boolean = false,
    ) {
        current?.cancel()
        _opening.value = Opening.Now
        current =
            viewModelScope.launch {
                try {
                    restored.join()
                    val video = read(uri)
                    splitter.open(video, settings.value.partSeconds * 1_000L, settings.value.quality)
                    if (cutsNow) splitter.start(Next.KEEP)
                    _opening.value = Opening.Done
                } catch (e: CancellationException) {
                    throw e
                } catch (e: SplitException) {
                    _opening.value = Opening.Failed(e.problem)
                } catch (_: Throwable) {
                    // why: a strange file may not close the app
                    _opening.value = Opening.Failed(Problem.NOT_A_VIDEO)
                }
            }
    }

    /** Back while a video opens, or after it failed: the last video is there again. */
    fun close() {
        current?.cancel()
        _opening.value = Opening.Done
    }
}

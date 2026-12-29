package com.wakit.app.clean

import com.wakit.app.work.Steps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** How far the look for junk is, and what it found until now. */
data class Searching(
    val isRunning: Boolean = false,
    val steps: Steps? = null,
    val junk: Map<String, Junk> = emptyMap(),
    /** The person stopped it, so what was found stays and nothing starts again by itself. */
    val isStopped: Boolean = false,
)

/**
 * The look for junk, in the app itself and not in a screen, so it goes on when the app is not on the screen. [onWork]
 * tells Android that it is going on.
 */
class JunkSearch(
    private val scope: CoroutineScope,
    private val finder: JunkFinder,
    private val onWork: () -> Unit = {},
) {
    private val _state = MutableStateFlow(Searching())
    val state = _state.asStateFlow()

    private var job: Job? = null // why: a newer look replaces the older one

    fun start(
        files: List<WhatsAppFile>,
        memory: Memory,
        before: Long,
        lookVideos: Boolean,
    ) {
        job?.cancel()
        _state.value = Searching(isRunning = true, junk = finder.known(files, memory))
        onWork()
        job =
            scope.launch {
                try {
                    finder.look(files.filter { it.changed in 1..<before }, memory, { steps ->
                        _state.update { it.copy(steps = steps, junk = finder.known(files, memory)) }
                    }, lookVideos)
                } finally {
                    withContext(NonCancellable) { memory.save() }
                    _state.update { it.copy(isRunning = false, steps = null) }
                }
            }
    }

    /** What was found until now stays. */
    fun stop() {
        job?.cancel()
        _state.update { it.copy(isRunning = false, steps = null, isStopped = true) }
    }

    /** Without calling it the person's stop: a move or another app replaces the look. */
    fun cancel() {
        job?.cancel()
        _state.update { it.copy(isRunning = false, steps = null) }
    }
}

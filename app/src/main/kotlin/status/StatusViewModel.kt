package com.wakit.app.status

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

enum class Filter { ALL, PHOTOS, VIDEOS }

/** What a save did, told once. */
data class SaveResult(
    val saved: Int,
    val failed: Int,
)

data class StatusState(
    val app: WhatsApp,
    val stage: Stage = Stage.LOOKING,
    val new: List<Status> = emptyList(),
    val saved: List<Status> = emptyList(),
    val showsSaved: Boolean = false,
    val filter: Filter = Filter.ALL,
    val chosen: Set<String> = emptySet(),
    val isSaving: Boolean = false,
    val result: SaveResult? = null,
) {
    val shown =
        (if (showsSaved) saved else new).filter { filter == Filter.ALL || it.isVideo == (filter == Filter.VIDEOS) }
}

class StatusViewModel(
    private val source: StatusSource,
    app: WhatsApp,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _state = MutableStateFlow(StatusState(app))
    val state = _state.asStateFlow()

    private var looking: Job? = null // why: a newer look replaces the older one

    /** Statuses come and go, so this runs each time the screen is shown. */
    fun look() {
        looking?.cancel()
        looking = viewModelScope.launch { show() }
    }

    fun choose(app: WhatsApp) {
        if (app == state.value.app) return
        _state.update { StatusState(app, filter = it.filter) }
        look()
    }

    fun showSaved(value: Boolean) = _state.update { it.copy(showsSaved = value, chosen = emptySet()) }

    fun show(filter: Filter) = _state.update { it.copy(filter = filter, chosen = emptySet()) }

    fun toggle(status: Status) =
        _state.update {
            it.copy(chosen = if (status.link in it.chosen) it.chosen - status.link else it.chosen + status.link)
        }

    fun chooseAll() = _state.update { state -> state.copy(chosen = state.shown.map { it.link }.toSet()) }

    fun chooseNone() = _state.update { it.copy(chosen = emptySet()) }

    fun saveChosen() = save(state.value.run { new.filter { it.link in chosen } })

    fun save(statuses: List<Status>) {
        if (state.value.isSaving || statuses.isEmpty()) return
        val app = state.value.app
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val saved = withContext(io) { statuses.count { trySave(app, it) } }
            show()
            _state.update {
                it.copy(isSaving = false, chosen = emptySet(), result = SaveResult(saved, statuses.size - saved))
            }
        }
    }

    fun onResultShown() = _state.update { it.copy(result = null) }

    private fun trySave(
        app: WhatsApp,
        status: Status,
    ) = try {
        source.save(app, status)
        true
    } catch (_: IOException) {
        false
    }

    private suspend fun show() {
        val app = state.value.app
        val found =
            withContext(io) {
                try {
                    source.find(app)
                } catch (_: IOException) {
                    null
                }
            }
        _state.update { now ->
            when {
                now.app != app -> now
                found == null -> now.copy(stage = Stage.NO_FOLDER, new = emptyList(), chosen = emptySet())
                else -> {
                    val links = (found.new + found.saved).map { it.link }.toSet()
                    val chosen = now.chosen.filter { it in links }.toSet()
                    now.copy(stage = Stage.READY, new = found.new, saved = found.saved, chosen = chosen)
                }
            }
        }
    }
}

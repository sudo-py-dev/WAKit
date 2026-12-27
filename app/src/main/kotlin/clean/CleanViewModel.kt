package com.wakit.app.clean

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wakit.app.folder.FileTree
import com.wakit.app.folder.Folders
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

/** Shows WhatsApp's files, and moves only those that the person chose. */
class CleanViewModel(
    private val folders: Folders,
    app: WhatsApp,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val _state = MutableStateFlow(CleanState(app))
    val state = _state.asStateFlow()

    private var looking: Job? = null // why: a newer look, or a move, replaces the older one

    /** WhatsApp changes the files all the time, so this runs each time a screen is shown. */
    fun look() {
        if (state.value.moving != null) return
        looking?.cancel()
        looking =
            viewModelScope.launch {
                val app = state.value.app
                val found = withContext(io) { orNull { read(app) } }
                if (found == null) {
                    _state.update { CleanState(app, Stage.NO_FOLDER, moved = it.moved) }
                    return@launch
                }
                val (tree, files, bin) = found
                val ids = files.map { it.id }.toSet() + bin.map { it.file.id }
                _state.update {
                    it.copy(stage = Stage.READY, files = files, bin = bin, chosen = it.chosen.intersect(ids))
                }
                val copies = withContext(io) { tree.copiesAmong(files) }
                _state.update { it.copy(copies = copies) }
            }
    }

    fun choose(app: WhatsApp) {
        if (app == state.value.app || state.value.moving != null) return
        _state.value = CleanState(app)
        look()
    }

    fun toggle(id: String) = _state.update { it.copy(chosen = if (id in it.chosen) it.chosen - id else it.chosen + id) }

    fun chooseOnly(ids: Collection<String>) = _state.update { it.copy(chosen = ids.toSet()) }

    fun moveToBin() {
        val files = state.value.run { files.filter { it.id in chosen } }
        move(files.size) { bin, onMoved ->
            val (batch, count) = bin.put(files, onMoved)
            Moved(count, files.size - count, toBin = true, batch = batch)
        }
    }

    fun putBackChosen() = putBack(state.value.run { bin.filter { it.file.id in chosen } })

    /** Undo of one move. It looks into the bin itself, because the list on the screen can be old. */
    fun undo(batch: Long) =
        move(1) { bin, _ ->
            val files = bin.files().filter { it.batch == batch }
            val count = bin.putBack(files)
            Moved(count, files.size - count, toBin = false)
        }

    fun emptyBin() =
        move(state.value.bin.size) { bin, _ ->
            bin.empty()
            Moved(0, 0, toBin = false)
        }

    fun onMovedShown() = _state.update { it.copy(moved = null) }

    private fun putBack(files: List<BinFile>) =
        move(files.size) { bin, onMoved ->
            val count = bin.putBack(files, onMoved)
            Moved(count, files.size - count, toBin = false)
        }

    /** One move at a time. Afterwards it looks again, so the screen shows what is really there. */
    private fun move(
        total: Int,
        work: suspend (Bin, (Int) -> Unit) -> Moved,
    ) {
        if (total == 0 || state.value.moving != null) return
        looking?.cancel()
        _state.update { it.copy(moving = Moving(0, total)) }
        viewModelScope.launch {
            val app = state.value.app
            val chosen = state.value.chosen
            val moved =
                withContext(io) {
                    orNull {
                        val tree = folders.find(app) ?: throw IOException("No access")
                        work(Bin(tree, now)) { done -> _state.update { it.copy(moving = Moving(done, total)) } }
                    }
                } ?: Moved(0, total, toBin = true)
            _state.update {
                val gone = if (moved.failed == 0) chosen else emptySet()
                it.without(gone).copy(
                    chosen = emptySet(),
                    moving = null,
                    moved = moved.takeIf { done -> done.count + done.failed > 0 },
                )
            }
            look()
        }
    }

    private suspend fun read(app: WhatsApp): Found? {
        val tree = folders.find(app) ?: return null
        val bin = Bin(tree, now)
        bin.removeOld()
        return Found(tree, tree.scan(), bin.files())
    }

    private data class Found(
        val tree: FileTree,
        val files: List<WhatsAppFile>,
        val bin: List<BinFile>,
    )

    private suspend fun <T> orNull(block: suspend () -> T?): T? =
        try {
            block()
        } catch (_: IOException) {
            null
        }
}

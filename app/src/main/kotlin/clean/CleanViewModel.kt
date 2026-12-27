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
import kotlinx.coroutines.NonCancellable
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
    private val finder: JunkFinder,
    private val memoryFor: (WhatsApp) -> Memory,
) : ViewModel() {
    private val _state = MutableStateFlow(CleanState(app))
    val state = _state.asStateFlow()

    /** More at a time does not help: Android's file provider is the slow part. */
    private val few = io.limitedParallelism(4)

    private var looking: Job? = null // why: a newer look, or a move, replaces the older one

    private var searching: Job? = null // why: another age, or a move, replaces the older search

    private val memories = mutableMapOf<WhatsApp, Memory>()

    /**
     * WhatsApp changes the files all the time, so this runs each time a screen is shown. What is known is on the
     * screen at once. A look that still runs goes on, or a big folder would never be finished.
     */
    fun look() {
        if (state.value.moving != null || looking?.isActive == true) return
        looking =
            viewModelScope.launch {
                val app = state.value.app
                val tree = withContext(io) { orNull { folders.find(app) } }
                if (tree == null) return@launch _state.update { it.startingWith(app, Stage.NO_FOLDER) }
                val memory = memoryOf(app)
                if (state.value.stage != Stage.READY) {
                    val known = withContext(io) { memory.files }
                    _state.update { it.copy(stage = Stage.READY, files = known, isCounting = !memory.isWhole) }
                }
                val whole = withContext(few) { orNull { readAll(tree, memory) } }
                // The folder went away while it was read
                if (whole == null) return@launch _state.update { it.startingWith(app, Stage.NO_FOLDER) }
                val (files, bin) = whole
                val ids = files.map { it.id }.toSet() + bin.map { it.file.id }
                _state.update {
                    it.copy(files = files, bin = bin, chosen = it.chosen.intersect(ids), isCounting = false)
                }
                withContext(io) { memory.save(files) }
                try {
                    val copies =
                        withContext(few) { tree.copiesAmong(files.filter { it.kind != Kind.STICKERS }, memory) }
                    _state.update { it.copy(copies = copies) }
                } finally {
                    // What was compared until now is kept, also when a move stops it
                    withContext(NonCancellable + io) { memory.save(files) }
                }
            }
    }

    private suspend fun memoryOf(app: WhatsApp): Memory =
        memories[app] ?: withContext(io) { memoryFor(app).apply { load() } }.also { memories[app] = it }

    private suspend fun readAll(
        tree: FileTree,
        memory: Memory,
    ): Pair<List<WhatsAppFile>, List<BinFile>> {
        val files = tree.scanAndTell(memory, now()) { known -> _state.update { it.copy(files = known) } }
        val bin = Bin(tree, now)
        bin.removeOld()
        return files to bin.files()
    }

    fun setMonths(months: Int) = _state.update { it.copy(months = months, before = monthsBefore(now(), months)) }

    /** Looks at the old photos that it does not know yet. What it finds is on the screen at once. */
    fun findJunk() {
        if (state.value.moving != null || state.value.stage != Stage.READY) return
        searching?.cancel()
        searching =
            viewModelScope.launch {
                val (app, files, before) = state.value.run { Triple(app, files, before) }
                val memory = memoryOf(app)

                fun show(search: Moving?) =
                    finder.known(files, memory).let { known ->
                        _state.update { it.copy(junk = known, search = search) }
                    }
                try {
                    finder.look(files.filter { it.changed in 1..<before }, memory, ::show)
                } finally {
                    show(null)
                    withContext(NonCancellable + io) { memory.save() }
                }
            }
    }

    fun choose(app: WhatsApp) {
        if (app == state.value.app || state.value.moving != null) return
        searching?.cancel()
        looking?.cancel()
        looking = null
        _state.update { it.startingWith(app).copy(moved = null) }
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
        searching?.cancel()
        looking?.cancel()
        looking = null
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

    private suspend fun <T> orNull(block: suspend () -> T?): T? =
        try {
            block()
        } catch (_: IOException) {
            null
        }
}

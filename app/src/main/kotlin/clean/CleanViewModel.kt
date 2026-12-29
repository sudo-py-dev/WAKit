package com.wakit.app.clean

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wakit.app.folder.Folders
import com.wakit.app.folder.Stage
import com.wakit.app.share.WhatsApp
import com.wakit.app.work.GoOn
import com.wakit.app.work.Steps
import com.wakit.app.work.Tally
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
    private val search: JunkSearch,
    private val memoryFor: (WhatsApp) -> Memory,
) : ViewModel() {
    private val _state = MutableStateFlow(CleanState(app))
    val state = _state.asStateFlow()

    /** More at a time does not help: Android's file provider is the slow part. */
    private val few = io.limitedParallelism(4)

    private var looking: Job? = null // why: a newer look, or a move, replaces the older one

    /** A stop in the same moment as a start: the start that has not run yet must not run. */
    private var searchToken = 0

    private val memories = mutableMapOf<WhatsApp, Memory>()

    init {
        // The look goes on in the app, so the screen only shows what it says
        viewModelScope.launch {
            search.state.collect { now ->
                _state.update { it.copy(junk = now.junk, search = now.steps, isSearchStopped = now.isStopped) }
            }
        }
    }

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
                val whole = withContext(few) { orNull { tree.readAll(memory, now, ::showKnown) } }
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

    /** Only what is known from the last look, for the first screen. None of WhatsApp's files are read for it. */
    fun recall() {
        if (state.value.stage == Stage.READY || looking?.isActive == true) return
        viewModelScope.launch {
            val app = state.value.app
            val isAllowed = withContext(io) { orNull { folders.find(app) } } != null
            val known = if (isAllowed) memoryOf(app).run { withContext(io) { files } } else emptyList()
            _state.update { if (it.app == app && it.stage != Stage.READY) it.copy(files = known) else it }
        }
    }

    private fun showKnown(files: List<WhatsAppFile>) = _state.update { it.copy(files = files) }

    private suspend fun memoryOf(app: WhatsApp): Memory =
        memories[app] ?: withContext(io) { memoryFor(app).apply { load() } }.also { memories[app] = it }

    fun setMonths(months: Int) =
        _state.update {
            it.copy(
                months = months,
                before = monthsBefore(now(), months),
                isSearchStopped = it.isSearchStopped && it.months == months,
            )
        }

    /** Looks at the old files that it does not know yet, or [again] at all. What it finds is on the screen at once. */
    fun findJunk(again: Boolean = false) {
        if (state.value.moving != null || state.value.stage != Stage.READY) return
        _state.update { it.copy(isSearchStopped = false) }
        val token = ++searchToken
        viewModelScope.launch {
            val (app, files, before) = state.value.run { Triple(app, files, before) }
            val videos = state.value.junkVideos
            val memory = memoryOf(app)
            if (again) finder.forget(files, memory)
            // The person pressed Stop while the memory was read: that wins
            if (token == searchToken) search.start(files, memory, before, videos)
        }
        if (again) look()
    }

    /** Videos are looked at too, or not any more. Turning it on looks at them now. */
    fun setVideos(on: Boolean) {
        if (state.value.junkVideos == on) return
        _state.update { it.copy(junkVideos = on) }
        if (on) findJunk(false)
    }

    /** What was found until now stays. */
    fun stopSearch() {
        searchToken++
        search.stop()
    }

    fun choose(app: WhatsApp) {
        if (app == state.value.app || state.value.moving != null) return
        searchToken++
        search.cancel()
        looking?.cancel()
        looking = null
        _state.update { it.startingWith(app).copy(moved = null) }
        look()
    }

    fun toggle(id: String) = _state.update { it.copy(chosen = if (id in it.chosen) it.chosen - id else it.chosen + id) }

    fun chooseOnly(ids: Collection<String>) = _state.update { it.copy(chosen = ids.toSet()) }

    fun moveToBin() {
        val files = state.value.run { files.filter { it.id in chosen } }
        move(Target.BIN, files.map { it.id }) { bin, goOn ->
            val (batch, tally) = bin.put(files, goOn)
            // Read from the bin: a file that moved has a new id there, which Undo and Restore need
            Moved(tally.done, tally.failed, Target.BIN, batch) to bin.filesOf(batch)
        }
    }

    fun restoreChosen() {
        val files = state.value.run { bin.filter { it.file.id in chosen } }
        move(Target.BACK, files.map { it.file.id }) { bin, goOn ->
            bin.putBack(files, goOn).to(Target.BACK) to emptyList<BinFile>()
        }
    }

    /** Undo of one move. It looks into the bin itself, because the list on the screen can be old. */
    fun undo(batch: Long) =
        move(Target.BACK, total = 1) { bin, goOn ->
            bin.putBack(bin.filesOf(batch), goOn).to(Target.BACK) to emptyList<BinFile>()
        }

    /**
     * For good. What is chosen in a list goes without the bin, after a question; what is chosen in the bin leaves it.
     */
    fun deleteForever(ids: Set<String>) {
        val here = state.value.run { files.filter { it.id in ids } }
        if (here.isNotEmpty()) {
            move(Target.GONE, here.map { it.id }) { bin, goOn ->
                bin.deleteNow(here, goOn).to(Target.GONE) to emptyList<BinFile>()
            }
            return
        }
        val inBin = state.value.run { bin.filter { it.file.id in ids } }
        move(Target.GONE, inBin.map { it.file.id }) { bin, goOn ->
            bin.delete(inBin, goOn).to(Target.GONE) to emptyList<BinFile>()
        }
    }

    /** After the file that is moving now. */
    fun stopMoving() = _state.update { it.copy(moving = it.moving?.copy(isStopping = true)) }

    fun onMovedShown() = _state.update { it.copy(moved = null) }

    private fun Tally.to(target: Target) = Moved(done, failed, target)

    private fun goOn(
        done: Int,
        total: Int,
    ): Boolean {
        _state.update { it.copy(moving = it.moving?.copy(done = done, total = total)) }
        return state.value.moving?.isStopping != true
    }

    /** One move at a time. The screen is told what moved, and what went to the bin, without reading it all again. */
    private fun move(
        to: Target,
        ids: List<String> = emptyList(),
        total: Int = ids.size,
        work: suspend (Bin, GoOn) -> Pair<Moved, List<BinFile>>,
    ) {
        if (total == 0 || state.value.moving != null) return
        searchToken++
        search.cancel()
        looking?.cancel()
        looking = null
        _state.update { it.copy(moving = Steps(0, total), isDeleting = to == Target.GONE) }
        viewModelScope.launch {
            val app = state.value.app
            val (moved, intoBin) =
                withContext(io) {
                    orNull { work(Bin(folders.find(app) ?: throw IOException("No access"), now = now), ::goOn) }
                } ?: (Moved(0, total, to) to emptyList<BinFile>())
            _state.update { it.after(moved, ids, intoBin) }
            // What came back, or less moved than the screen says: only then is there something to read again
            if (to == Target.BACK || moved.failed > 0) look()
        }
    }
}

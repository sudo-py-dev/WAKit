package com.wakit.app.sticker

import android.net.Uri
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import com.wakit.app.work.Steps
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The stickers wait in the phone's memory, so more would be too much for a small phone. */
internal const val MOST_AT_ONCE = 60

private const val FILES = "import"
private const val SOURCE = "importFrom"
private const val TARGET = "importTo"
private const val LEFT_OUT = "importNot"

/** Looks at the chosen files, shows them, and adds those that the person wants. */
class StickerImport(
    private val store: PackStore,
    private val saved: SavedStateHandle,
    private val io: CoroutineDispatcher,
    private val scope: CoroutineScope,
    private val state: MutableStateFlow<StickersState>,
    private val nameOf: (Uri) -> String,
    private val convert: (Uri) -> Converted,
    private val open: (String?) -> Unit,
) {
    private var looking: Job? = null // why: a new choice stops the one before

    /** The open pack is the first suggestion, when it still has room. */
    fun look(
        files: List<Uri>,
        source: Source,
    ) {
        if (files.isEmpty() || state.value.check?.isAdding == true) return
        saved[LEFT_OUT] = null
        saved[SOURCE] = source.name
        saved[TARGET] =
            state.value.open
                ?.takeIf { it.room > 0 }
                ?.id
        saveFiles(files.take(MOST_AT_ONCE))
        if (files.size > MOST_AT_ONCE) state.update { it.copy(result = StickerResult.TOO_MANY) }
        goOn()
    }

    /** Also after Android closed the app in the middle: the same files are looked at again. */
    fun goOn() {
        val files = saved.get<Array<String>>(FILES)?.map { it.toUri() } ?: return
        val source = saved.get<String>(SOURCE)?.let(Source::valueOf) ?: return
        val leftOut = saved.get<IntArray>(LEFT_OUT)?.toSet().orEmpty()
        looking?.cancel()
        looking =
            scope.launch {
                val first = Checking(source, leftOut = leftOut, packId = saved[TARGET], work = Steps(0, files.size))
                state.update { it.copy(check = first) }
                for ((number, file) in files.withIndex()) {
                    if (state.value.check
                            ?.work
                            ?.isStopping == true
                    ) {
                        break
                    }
                    val draft = read(number, file, source)
                    change { it.copy(drafts = it.drafts + draft, work = it.work?.copy(done = number + 1)) }
                }
                change { it.copy(work = null) }
                saveLeft()
            }
    }

    private suspend fun read(
        id: Int,
        file: Uri,
        source: Source,
    ): Draft {
        val name = attempt(io) { nameOf(file) }.getOrDefault("")
        val made =
            attempt(io) {
                if (source == Source.TELEGRAM) convert(file) else null.also { store.check(file) }
            }
        val why = made.exceptionOrNull()?.let { (it as? NotTaken)?.why ?: Why.BROKEN }
        return Draft(id, file, name, made.getOrNull(), why)
    }

    fun toggle(draft: Draft) {
        change { it.copy(leftOut = if (draft.id in it.leftOut) it.leftOut - draft.id else it.leftOut + draft.id) }
        // While it looks, the numbers are those of the saved files. After that they are written anew
        if (state.value.check?.work == null) saveLeft() else saved[LEFT_OUT] = leftOut().toIntArray()
    }

    fun into(packId: String?) {
        saved[TARGET] = packId
        change { it.copy(packId = packId) }
    }

    fun stop() = change { it.copy(work = it.work?.copy(isStopping = true)) }

    fun close() {
        looking?.cancel()
        saved[FILES] = null
        state.update { it.copy(check = null) }
    }

    /** [name] gives a new pack its name. What was not added, because of a stop or a full phone, is still there. */
    fun add(name: () -> String) {
        val now = state.value.check?.takeIf { it.work == null } ?: return
        val batches = now.batches(state.value.packs)
        val total = batches.sumOf { it.drafts.size }
        if (total == 0) return
        change { it.copy(work = Steps(0, total), isAdding = true) }
        scope.launch {
            var target: Pack? = null // why: the first sticker of a new pack makes it
            for (batch in batches) {
                target = batch.pack
                for (draft in batch.drafts) {
                    if (state.value.check
                            ?.work
                            ?.isStopping == true
                    ) {
                        break
                    }
                    val added = attempt(io) { put(target, draft, name) }.getOrNull() ?: break
                    target = added
                    change { it.copy(drafts = it.drafts - draft, work = it.work?.run { copy(done = done + 1) }) }
                    saved[TARGET] = added.id
                    saveLeft()
                }
                if (batch.drafts.any {
                        it in
                            state.value.check
                                ?.drafts
                                .orEmpty()
                    }
                ) {
                    break
                }
            }
            finish(target?.id, batches.size)
        }
    }

    private fun put(
        pack: Pack?,
        draft: Draft,
        name: () -> String,
    ): Pack =
        when {
            draft.ready != null ->
                store.addReady(pack?.id, name(), draft.ready.bytes, draft.ready.isMoving)
            pack == null -> store.start(name(), draft.uri)
            else -> store.add(pack.id, draft.uri)
        }

    /** One pack opens. After several, the list shows them all. */
    private fun finish(
        lastId: String?,
        packs: Int,
    ) {
        val left = state.value.check ?: return
        if (left.chosen.isEmpty()) {
            open(lastId.takeIf { packs == 1 })
            return close()
        }
        val result = if (left.work?.isStopping == true) null else StickerResult.FAILED
        state.update {
            it.copy(check = left.copy(work = null, isAdding = false, packId = lastId ?: left.packId), result = result)
        }
    }

    private fun change(how: (Checking) -> Checking) = state.update { it.copy(check = it.check?.let(how)) }

    private fun leftOut() =
        state.value.check
            ?.leftOut
            .orEmpty()

    /** Only what is still there. The numbers start from 0 again when Android closes the app. */
    private fun saveLeft() {
        val drafts =
            state.value.check
                ?.drafts
                .orEmpty()
        saveFiles(drafts.map { it.uri })
        saved[LEFT_OUT] = drafts.indices.filter { drafts[it].id in leftOut() }.toIntArray()
    }

    private fun saveFiles(files: List<Uri>) {
        saved[FILES] = files.map { "$it" }.toTypedArray()
    }
}

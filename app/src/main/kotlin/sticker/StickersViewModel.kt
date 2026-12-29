package com.wakit.app.sticker

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wakit.app.work.Steps
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

private const val PACK = "pack"
private const val STICKER = "sticker"
private const val LOOK = "look"

class StickersViewModel(
    private val store: PackStore,
    private val saved: SavedStateHandle,
    private val io: CoroutineDispatcher,
    /** A Telegram file, changed into a sticker that is ready. */
    private val convert: (Uri) -> Converted = { throw IOException("No converter") },
) : ViewModel() {
    private val _state = MutableStateFlow(StickersState(openId = saved[PACK]))
    val state = _state.asStateFlow()

    private var opening: Job? = null // why: a new press stops the one before
    private var cutting: Job? = null // why: the same

    init {
        viewModelScope.launch {
            val packs = withContext(io) { store.packs }
            val stickerId = saved.get<Int>(STICKER)
            packs.value.find { it.id == saved.get<String>(PACK) }?.stickers?.find { it.id == stickerId }?.let {
                openCrop(it, saved.get<FloatArray>(LOOK)?.toLook() ?: it.look)
            }
            packs.collect { now -> _state.update { it.copy(packs = now) } }
        }
    }

    fun open(pack: Pack?) {
        saved[PACK] = pack?.id
        _state.update { it.copy(openId = pack?.id) }
    }

    /** Into the open pack, or into a new one with the [name]. Each photo is kept as soon as it is ready. */
    fun add(
        photos: List<Uri>,
        name: String,
    ) {
        if (photos.isEmpty() || _state.value.adding != null) return
        _state.update { it.copy(adding = Steps(0, photos.size)) }
        viewModelScope.launch {
            var target = _state.value.open // why: the first photo that works makes the new pack
            var broken = 0 // why: counts
            val taken = photos.take(target?.room ?: MOST_STICKERS)
            for ((number, photo) in taken.withIndex()) {
                if (_state.value.adding?.isStopping == true) break
                _state.update { it.copy(adding = it.adding?.copy(done = number, total = taken.size)) }
                val now = target
                val added = trying { if (now == null) store.start(name, photo) else store.add(now.id, photo) }
                if (added == null) broken++
                if (added != null && now == null) open(added)
                target = added ?: now
            }
            val result =
                when {
                    broken > 0 -> StickerResult.Broken(broken)
                    // After a stop the pack may still have room
                    taken.size < photos.size && _state.value.adding?.isStopping != true -> StickerResult.Full
                    else -> null
                }
            _state.update { it.copy(adding = null, result = result) }
        }
    }

    /** Into the open pack, or into a new one, each Telegram file turned into a ready sticker. */
    fun addTelegram(
        files: List<Uri>,
        name: String,
    ) {
        if (files.isEmpty() || _state.value.adding != null) return
        _state.update { it.copy(adding = Steps(0, files.size)) }
        viewModelScope.launch {
            var target = _state.value.open
            var broken = 0
            var mixed = false
            val taken = files.take(target?.room ?: MOST_STICKERS)
            for ((number, file) in taken.withIndex()) {
                if (_state.value.adding?.isStopping == true) break
                _state.update { it.copy(adding = it.adding?.copy(done = number, total = taken.size)) }
                val made = trying { convert(file) }
                if (made == null) {
                    broken++
                    continue
                }
                val now = target
                if (now != null && now.stickers.isNotEmpty() && now.isAnimated != made.isMoving) {
                    mixed = true
                    break
                }
                val added =
                    trying {
                        if (now == null) {
                            store.addReady(null, name, made.bytes, made.isMoving)
                        } else {
                            store.addReady(now.id, name, made.bytes, made.isMoving)
                        }
                    }
                if (added == null) broken++
                if (added != null && now == null) open(added)
                target = added ?: now
            }
            val result =
                when {
                    mixed -> StickerResult.Mixed
                    broken > 0 -> StickerResult.BrokenFiles(broken)
                    taken.size < files.size && _state.value.adding?.isStopping != true -> StickerResult.Full
                    else -> null
                }
            _state.update { it.copy(adding = null, result = result) }
        }
    }

    /** After the photo that is being made now. */
    fun stopAdding() = _state.update { it.copy(adding = it.adding?.copy(isStopping = true)) }

    fun openCrop(sticker: Sticker) = openCrop(sticker, sticker.look)

    private fun openCrop(
        sticker: Sticker,
        look: Look,
    ) {
        val packId = _state.value.openId ?: return
        opening?.cancel()
        opening =
            viewModelScope.launch {
                val photo = trying { store.photo(packId, sticker) }
                if (photo == null) return@launch _state.update { it.copy(result = StickerResult.Failed) }
                saved[STICKER] = sticker.id
                saved[LOOK] = look.toNumbers()
                _state.update { it.copy(cropping = Cropping(sticker, photo, look)) }
                cutIfAsked(packId)
            }
    }

    fun setLook(look: Look) {
        saved[LOOK] = look.toNumbers()
        _state.update { it.copy(cropping = it.cropping?.copy(look = look)) }
        _state.value.openId?.let(::cutIfAsked)
    }

    private fun cutIfAsked(packId: String) {
        val now = _state.value.cropping?.takeIf { it.isCutting } ?: return
        if (cutting?.isActive == true) return
        cutting =
            viewModelScope.launch {
                val cut = trying { store.cut(packId, now.sticker) ?: throw IOException("Nothing stands out") }
                // The person may have turned it off meanwhile
                val isAsked = _state.value.cropping?.isCutting == true
                _state.update { it.copy(cropping = it.cropping?.copy(cut = cut)) }
                if (cut == null && isAsked) {
                    _state.value.cropping?.let { setLook(it.look.withCutOut(false)) }
                    _state.update { it.copy(result = StickerResult.NotCut) }
                }
            }
    }

    /** Back does the same as Done, so nothing is lost. */
    fun finishCrop() =
        closeCrop { packId, now ->
            store.crop(packId, now.sticker.id, now.look, now.cut)
        }

    fun removeSticker() = closeCrop { packId, now -> store.remove(packId, now.sticker.id) }

    private fun closeCrop(then: (String, Cropping) -> Unit) {
        val now = _state.value.cropping ?: return
        val packId = _state.value.openId ?: return
        cutting?.cancel()
        saved[STICKER] = null
        saved[LOOK] = null
        _state.update { it.copy(cropping = null) }
        change { then(packId, now) }
    }

    fun rename(name: String) {
        val pack = _state.value.open ?: return
        change { store.rename(pack.id, name.trim()) }
    }

    fun deletePack() {
        val pack = _state.value.open ?: return
        open(null)
        change { store.delete(pack.id) }
    }

    fun onResultShown() = _state.update { it.copy(result = null) }

    private fun change(work: () -> Unit) {
        viewModelScope.launch {
            if (trying(work) == null) _state.update { it.copy(result = StickerResult.Failed) }
        }
    }

    /** Null when it did not work: a strange photo, a full phone, or a file that is gone. */
    private suspend fun <T : Any> trying(work: () -> T): T? =
        try {
            withContext(io) { work() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            // why: one photo may not close the app
            null
        }
}

private fun Look.toNumbers() =
    floatArrayOf(shape.ordinal.toFloat(), zoom, middleX, middleY, if (isCutOut) 1f else 0f, turn)

/** Null when an older version of the app left it. */
private fun FloatArray.toLook() =
    if (size == 6) Look(Shape.entries[this[0].toInt()], this[1], this[2], this[3], this[4] == 1f, this[5]) else null

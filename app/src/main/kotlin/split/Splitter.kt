package com.wakit.app.split

import com.wakit.app.share.WhatsApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

/** Makes one part of the video. */
fun interface PartMaker {
    suspend fun make(
        job: SplitJob,
        part: Part,
        out: File,
        onProgress: (Float) -> Unit,
    )
}

/** Copies the finished parts to the gallery. */
fun interface PartSaver {
    suspend fun save(parts: List<File>)
}

/**
 * Splits one video at a time. It belongs to the app and not to a screen, so it goes on when the person leaves.
 * A part is finished when its file has its real name, so what is done is always read from the files.
 * Call it from the main thread.
 */
class Splitter(
    folder: File,
    private val maker: PartMaker,
    private val saver: PartSaver,
    private val scope: CoroutineScope,
    io: CoroutineDispatcher,
    private val now: () -> Long = System::currentTimeMillis,
    private val freeBytes: () -> Long,
    private val onWork: () -> Unit = {},
) {
    private val disk = io.limitedParallelism(1) // one after the other, so an old save never wins
    private val files = PartFolder(folder)
    private val _state = MutableStateFlow(SplitState())
    val state = _state.asStateFlow()

    private var running: Job? = null // why: the one piece of work that can be stopped

    /** Brings back the last video. Parts older than a day are removed. */
    fun restore() =
        scope.launch {
            val found =
                withContext(disk) {
                    files.load(madeAfter = now() - KEEP_MS)?.let { SplitState(it, files.finished(it)) }
                } ?: return@launch
            _state.update { if (it.job == null) found else it }
        }

    /** Goes on with what was stopped when Android closed the app. */
    fun resume() {
        val job = state.value.job ?: return
        val nothingToDo = job.next == null || (job.next == Next.SEND && state.value.isReady)
        if (state.value.work == Work.Idle && !nothingToDo) work()
    }

    fun open(
        video: Video,
        partMs: Long,
        quality: Quality,
    ) = replace(SplitJob(newId(), video, partMs, quality, now()))

    fun setLength(partMs: Long) = change { it.copy(partMs = partMs) }

    fun setQuality(quality: Quality) = change { it.copy(quality = quality) }

    fun start(
        next: Next,
        target: WhatsApp? = null,
    ) {
        updateJob { it.copy(next = next, target = target) }
        val onlySend = next == Next.SEND && state.value.isReady
        when {
            state.value.isBusy -> Unit
            onlySend -> _state.update { it.copy(work = Work.Idle) }
            else -> work()
        }
    }

    /** Finished parts stay, so starting again is quick. */
    fun cancel() {
        running?.cancel()
        updateJob { it.copy(next = null) }
        _state.update { it.copy(work = Work.Idle) }
    }

    fun onSent(last: Int) = updateJob { it.copy(next = null, sent = last) }

    fun file(
        job: SplitJob,
        part: Int,
    ) = files.file(job, part)

    private fun change(edit: (SplitJob) -> SplitJob) {
        val old = state.value.job ?: return
        val new = edit(old)
        if (new != old) replace(new.copy(id = newId(), createdAt = now(), next = null, sent = 0, saved = false))
    }

    private fun replace(job: SplitJob) {
        val before = running
        before?.cancel()
        _state.value = SplitState(job)
        scope.launch(disk) {
            before?.join()
            files.save(job)
            files.keepOnly(job)
        }
    }

    private fun updateJob(edit: (SplitJob) -> SplitJob) {
        _state.update { it.copy(job = it.job?.let(edit)) }
        val job = state.value.job ?: return
        scope.launch(disk) { files.save(job) }
    }

    private fun work() {
        val job = state.value.job ?: return
        val before = running
        _state.update { it.copy(work = Work.Making(firstMissing(it), 0f)) }
        running =
            scope.launch {
                before?.cancelAndJoin()
                try {
                    makeAll(job)
                    if (state.value.job?.next == Next.SAVE) saveAll(job)
                    show(job) { it.copy(work = Work.Idle) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: SplitException) {
                    show(job) { it.copy(work = Work.Stopped(e.problem, missingBytes(it))) }
                } catch (_: Throwable) {
                    // why: nothing here may close the app, not even too little memory
                    show(job) { it.copy(work = Work.Stopped(Problem.FAILED)) }
                }
            }
        onWork()
    }

    private suspend fun makeAll(job: SplitJob) {
        if (missingBytes(state.value) > 0) throw SplitException(Problem.NO_SPACE)
        job.parts.filter { it.number !in state.value.done }.forEach { part ->
            show(job) { it.copy(work = Work.Making(part.number, 0f)) }
            try {
                make(job, part)
            } catch (e: SplitException) {
                if (e.problem != Problem.FAILED) throw e
                make(job, part) // once more: a busy phone can refuse the first time
            }
            show(job) { it.copy(done = it.done + part.number) }
        }
    }

    private suspend fun make(
        job: SplitJob,
        part: Part,
    ) {
        val finished = file(job, part.number)
        val half = File(finished.path + ".half")
        try {
            withContext(disk) { finished.parentFile?.mkdirs() }
            maker.make(job, part, half) { done -> show(job) { it.copy(work = Work.Making(part.number, done)) } }
            if (!withContext(disk) { half.renameTo(finished) }) throw SplitException(Problem.FAILED)
        } finally {
            scope.launch(disk) { half.delete() }
        }
    }

    private suspend fun saveAll(job: SplitJob) {
        show(job) { it.copy(work = Work.Saving) }
        try {
            saver.save(job.parts.map { file(job, it.number) })
        } catch (e: IOException) {
            throw SplitException(Problem.CANNOT_SAVE, e)
        }
        updateJob { it.copy(next = null, saved = true) }
    }

    /** Late news from a job that was replaced is dropped. */
    private fun show(
        job: SplitJob,
        edit: (SplitState) -> SplitState,
    ) = _state.update { if (it.job?.id == job.id) edit(it) else it }

    private fun missingBytes(state: SplitState): Long {
        val job = state.job ?: return 0
        val missing = job.parts.filter { it.number !in state.done }.sumOf { it.lengthMs }
        val forGallery = if (job.next == Next.SAVE) job.video.durationMs else 0
        return (bytesFor(missing + forGallery, job.quality.sizeOf(job.video.size)) - freeBytes()).coerceAtLeast(0)
    }

    private fun firstMissing(state: SplitState) =
        state.job
            ?.parts
            ?.firstOrNull { it.number !in state.done }
            ?.number ?: 1

    private fun newId() = UUID.randomUUID().toString()

    private companion object {
        const val KEEP_MS = 24 * 60 * 60 * 1_000L
    }
}

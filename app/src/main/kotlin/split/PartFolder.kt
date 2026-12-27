package com.wakit.app.split

import java.io.File
import java.io.IOException
import java.util.Locale

/** The files of the video that is split now. Everything in here can be made again. */
internal class PartFolder(
    private val folder: File,
) {
    private val store = JobStore(folder)

    fun file(
        job: SplitJob,
        part: Int,
    ) = File(File(folder, job.id), "part-%03d.mp4".format(Locale.ROOT, part))

    fun finished(job: SplitJob) =
        job.parts
            .map { it.number }
            .filter { file(job, it).exists() }
            .toSet()

    /** An older video is removed, with its parts. */
    fun load(madeAfter: Long): SplitJob? {
        val job = store.load()?.takeIf { it.createdAt > madeAfter }
        if (job == null) folder.deleteRecursively()
        return job
    }

    /** Not saved means only that the parts are not there after a restart. The work itself goes on. */
    fun save(job: SplitJob) {
        try {
            store.save(job)
        } catch (_: IOException) {
            store.clear()
        }
    }

    fun keepOnly(job: SplitJob) {
        folder
            .listFiles()
            ?.filter { it.isDirectory && it.name != job.id && it.name != SHARED }
            ?.forEach { it.deleteRecursively() }
    }

    companion object {
        /** The folder for copies of shared videos. It goes away together with the parts. */
        const val SHARED = "shared"
    }
}

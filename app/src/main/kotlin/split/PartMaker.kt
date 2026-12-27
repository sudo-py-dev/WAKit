package com.wakit.app.split

import java.io.File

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

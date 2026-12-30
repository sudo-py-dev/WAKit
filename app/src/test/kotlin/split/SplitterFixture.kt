package com.wakit.app.split

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File

/** A [Splitter] that writes small text files in place of videos. */
abstract class SplitterFixture {
    @get:Rule val temporary = TemporaryFolder()

    protected val video = Video("content://gallery/1", 205_000, VideoSize(1920, 1080))
    protected val made = mutableListOf<Int>()
    protected val saved = mutableListOf<String>()
    protected val folder get() = File(temporary.root, "split")

    protected val writes =
        PartMaker { _, part, out, _ ->
            made += part.number
            out.writeText("part ${part.number}")
        }

    protected fun TestScope.splitter(
        maker: PartMaker = writes,
        saver: PartSaver = PartSaver { files -> saved += files.map { it.readText() } },
        free: Long = Long.MAX_VALUE,
        now: Long = 1_000,
        canRead: () -> Boolean = { true },
    ) = StandardTestDispatcher(testScheduler).let {
        Splitter(folder, maker, saver, CoroutineScope(it), it, { now }, { free }, { canRead() })
    }

    protected fun Splitter.openVideo() = open(video, 60_000, Quality.P720)

    protected fun parts(splitter: Splitter) = File(folder, "${splitter.state.value.job?.id}").list().orEmpty().sorted()
}

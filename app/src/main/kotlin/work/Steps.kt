package com.wakit.app.work

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.IOException

/** How far a long work is. [isStopping] means that the person pressed Stop. */
data class Steps(
    val done: Int,
    val total: Int,
    val isStopping: Boolean = false,
)

/** Hears how far the work is before each piece. False stops it there. */
typealias GoOn = (done: Int, total: Int) -> Boolean

/** What was not even tried, because of a stop, is in neither number. */
data class Tally(
    val done: Int = 0,
    val failed: Int = 0,
) {
    val tried get() = done + failed
}

/** Does the [work] for each piece, in order. A piece that fails does not stop the others. */
suspend fun <T> List<T>.eachWhile(
    goOn: GoOn,
    work: (T) -> Unit,
): Tally {
    val context = currentCoroutineContext()
    // One more than the pieces, so it also hears that all is done
    return (0..size)
        .asSequence()
        .takeWhile { done ->
            context.ensureActive()
            goOn(done, size)
        }.filter { it < size }
        .fold(Tally()) { tally, number ->
            try {
                work(get(number))
                tally.copy(done = tally.done + 1)
            } catch (_: IOException) {
                tally.copy(failed = tally.failed + 1)
            }
        }
}

/** Does the [work] for each piece, [atOnce] at a time. A piece that fails does not stop the others. */
suspend fun <T> List<T>.eachAtOnce(
    atOnce: Int,
    goOn: GoOn,
    work: suspend (T) -> Unit,
): Tally =
    coroutineScope {
        val together = atOnce.coerceAtLeast(1)
        var tally = Tally()
        for (start in 0 until size step together) {
            currentCoroutineContext().ensureActive()
            if (!goOn(start, size)) break
            val chunk = subList(start, minOf(start + together, size))
            val went = chunk.map { piece -> async { worked(piece, work) } }.awaitAll()
            tally = Tally(tally.done + went.count { it }, tally.failed + went.count { !it })
        }
        tally
    }

/** True when the piece went. A file that is gone does not stop the others. */
private suspend fun <T> worked(
    piece: T,
    work: suspend (T) -> Unit,
): Boolean =
    try {
        work(piece)
        true
    } catch (_: IOException) {
        false
    }

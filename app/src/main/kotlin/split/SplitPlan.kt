package com.wakit.app.split

/** One piece of the video. The first frame is at [startMs], and the frame at [endMs] is already in the next part. */
data class Part(
    val number: Int,
    val startMs: Long,
    val endMs: Long,
) {
    val lengthMs get() = endMs - startMs
}

/** Shorter than this, WhatsApp and some encoders refuse a video. */
private const val SHORTEST_MS = 1_000L

val PART_SECONDS = 10..180

/** WhatsApp takes this many files at once. */
const val GROUP = 30

/** Every moment of the video is in exactly one part, and no part is longer than [partMs]. */
fun planParts(
    durationMs: Long,
    partMs: Long,
): List<Part> {
    require(partMs >= SHORTEST_MS * 2) { "Parts are too short" }
    if (durationMs <= 0) return emptyList()
    val cuts = (0 until durationMs step partMs).toMutableList()
    // A video of 60.04 s would end with a part of one frame, so the last cut moves back a little
    if (cuts.size > 1 && durationMs - cuts.last() < SHORTEST_MS) cuts[cuts.lastIndex] = durationMs - SHORTEST_MS
    return cuts.mapIndexed { index, start -> Part(index + 1, start, cuts.getOrElse(index + 1) { durationMs }) }
}

/** The next numbers to send, when [sent] of [total] parts already went out. After the last group it starts again. */
fun nextGroup(
    sent: Int,
    total: Int,
): IntRange {
    val first = if (sent >= total) 1 else sent + 1
    return first..minOf(first + GROUP - 1, total)
}

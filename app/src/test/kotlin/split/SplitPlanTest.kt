package com.wakit.app.split

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitPlanTest {
    private fun lengths(
        durationMs: Long,
        partMs: Long = 60_000,
    ) = planParts(durationMs, partMs).map { it.lengthMs }

    @Test
    fun `a video of 3 minutes 25 is 4 parts`() =
        assertEquals(listOf(60_000L, 60_000L, 60_000L, 25_000L), lengths(205_000))

    @Test
    fun `the last part of 2 seconds stays`() = assertEquals(listOf(60_000L, 2_000L), lengths(62_000))

    @Test
    fun `a short video is one part`() = assertEquals(listOf(12_000L), lengths(12_000))

    @Test
    fun `a full minute is one part`() = assertEquals(listOf(60_000L), lengths(60_000))

    @Test
    fun `one frame too many does not make a part of one frame`() =
        assertEquals(listOf(59_040L, 1_000L), lengths(60_040))

    @Test
    fun `nothing is lost, repeated or too long, for any length`() {
        for (duration in 1L..400_000L step 37) {
            for (part in listOf(10_000L, 30_000L, 60_000L, 90_000L, 180_000L)) {
                val parts = planParts(duration, part)
                assertEquals(0L, parts.first().startMs)
                assertEquals(duration, parts.last().endMs)
                assertTrue(parts.zipWithNext().all { (a, b) -> a.endMs == b.startMs })
                assertTrue(parts.all { it.lengthMs in 1..part })
                assertEquals(parts.indices.map { it + 1 }, parts.map { it.number })
            }
        }
    }

    @Test
    fun `an empty video has no parts`() = assertEquals(emptyList<Part>(), planParts(0, 60_000))

    @Test
    fun `many parts go in groups`() {
        assertEquals(1..4, nextGroup(sent = 0, total = 4))
        assertEquals(1..30, nextGroup(sent = 0, total = 70))
        assertEquals(31..60, nextGroup(sent = 30, total = 70))
        assertEquals(61..70, nextGroup(sent = 60, total = 70))
        assertEquals("after the last group it starts again", 1..30, nextGroup(sent = 70, total = 70))
    }
}

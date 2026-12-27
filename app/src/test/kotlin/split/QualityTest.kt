package com.wakit.app.split

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QualityTest {
    private val fullHd = VideoSize(1920, 1080)
    private val phone4k = VideoSize(2160, 3840)

    @Test
    fun `a big video gets the chosen size, also when it stands`() {
        assertEquals(VideoSize(1280, 720), Quality.P720.sizeOf(fullHd))
        assertEquals(VideoSize(1080, 1920), Quality.P1080.sizeOf(phone4k))
    }

    @Test
    fun `a small video is never made bigger`() {
        val small = VideoSize(640, 360)
        Quality.entries.forEach { assertEquals(small, it.sizeOf(small)) }
    }

    @Test
    fun `the original quality keeps the size`() = assertEquals(phone4k, Quality.ORIGINAL.sizeOf(phone4k))

    @Test
    fun `a sharper video needs more space`() {
        val needs = Quality.entries.map { bytesFor(60_000, it.sizeOf(phone4k)) }
        assertEquals(needs.sorted(), needs)
        assertTrue("One minute in 720p: ${needs.first()}", needs.first() in 30_000_000..50_000_000)
    }
}

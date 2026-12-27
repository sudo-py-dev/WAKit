package com.wakit.app.crash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CrashReportTest {
    @Test
    fun `the report has no message of the error`() {
        val error = IllegalStateException("Dana's photo.jpg", IllegalArgumentException("+972 50"))
        val report = crashReport(error, "STATUS")
        assertFalse(report, "Dana" in report || "972" in report)
        assertTrue(report, "Error: java.lang.IllegalStateException" in report)
        assertTrue(report, "Cause: java.lang.IllegalArgumentException" in report)
        assertTrue(report, "Screen: status" in report)
        assertEquals(8, report.lines().count { it.startsWith("Code: ") })
    }

    @Test
    fun `causes in a circle come to an end`() {
        val first = RuntimeException()
        first.initCause(RuntimeException(first))
        assertTrue(crashReport(first, "").isNotEmpty())
    }
}

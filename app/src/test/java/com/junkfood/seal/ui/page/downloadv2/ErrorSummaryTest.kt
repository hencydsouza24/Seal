package com.junkfood.seal.ui.page.downloadv2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ErrorSummaryTest {
    @Test
    fun picksTheLastErrorLine() {
        assertEquals(
            "Video unavailable",
            errorSummary("WARNING: slow\nERROR: Video unavailable\ntraceback tail"),
        )
    }

    @Test
    fun fallsBackToLastLineOrNull() {
        assertEquals("boom", errorSummary("first\nboom\n"))
        assertNull(errorSummary(null))
        assertNull(errorSummary("  \n"))
    }
}

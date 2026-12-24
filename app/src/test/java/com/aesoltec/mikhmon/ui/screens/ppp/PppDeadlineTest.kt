package com.aesoltec.mikhmon.ui.screens.ppp

import org.junit.Assert.*
import org.junit.Test

class PppDeadlineTest {
    @Test fun computesRouterLocalDeadlineAcrossMidnight() {
        assertEquals("2027-01-01" to "01:00:00", pppDeadline("2026-12-31", "23:00:00", "2h"))
        assertEquals("jan/01/2027" to "01:00:00", pppDeadline("dec/31/2026", "23:00:00", "02:00:00"))
    }
    @Test fun rejectsInvalidDurationsAndUnsafeNames() {
        assertFalse(validPppInterval("0s"))
        assertFalse(validPppInterval("1d;bad"))
        assertFalse(validPppInterval("999999999999999999999d"))
        assertThrows(IllegalArgumentException::class.java) { pppExpiryEvent("a;bad") }
    }
}

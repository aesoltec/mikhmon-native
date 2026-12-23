package com.aesoltec.mikhmon.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RouterOsFormatTest {

    @Test
    fun parseDuration_handlesWeeksDaysHoursMinutesSeconds() {
        assertEquals(0L, RouterOsFormat.parseDuration("0s"))
        assertEquals(5L, RouterOsFormat.parseDuration("5s"))
        assertEquals(90L, RouterOsFormat.parseDuration("1m30s"))
        assertEquals(3600L + 120L + 5L, RouterOsFormat.parseDuration("1h2m5s"))
        assertEquals(86400L + 3600L, RouterOsFormat.parseDuration("1d1h"))
        assertEquals(7 * 86400L, RouterOsFormat.parseDuration("1w"))
        assertNull(RouterOsFormat.parseDuration(""))
        assertNull(RouterOsFormat.parseDuration("abc"))
    }

    @Test
    fun humanDuration_formatsReadable() {
        assertEquals("1d 2h", RouterOsFormat.humanDuration("1d2h", keepSeconds = false))
        assertEquals("1h 1m 01s", RouterOsFormat.humanDuration("1h1m1s"))
        assertEquals("00s", RouterOsFormat.humanDuration("0s"))
    }

    @Test
    fun formatBytes_usesBinaryUnits() {
        assertEquals("512 B", RouterOsFormat.formatBytes(512L))
        assertEquals("1.0 KB", RouterOsFormat.formatBytes(1024L))
        assertEquals("1.0 MB", RouterOsFormat.formatBytes(1_048_576L))
        assertEquals("1.5 GB", RouterOsFormat.formatBytes(1_610_612_736L))
        assertEquals("", RouterOsFormat.formatBytes((null as String?)))
    }

    @Test
    fun parsePrice_handlesDotAndCommaSeparators() {
        assertEquals(10000L, RouterOsFormat.parsePrice("Rp 10.000"))
        assertEquals(1500L, RouterOsFormat.parsePrice("1,500"))
        assertEquals(1500L, RouterOsFormat.parsePrice("1.500,50"))
        assertEquals(1500L, RouterOsFormat.parsePrice("1,500.50"))
        assertEquals(10L, RouterOsFormat.parsePrice("10,5"))
        assertEquals(0L, RouterOsFormat.parsePrice(""))
    }

    @Test
    fun shortDateTime_convertsRouterOsDate() {
        assertEquals("23/12/2026 10:20", RouterOsFormat.shortDateTime("dec/23/2026 10:20:30"))
        assertEquals("", RouterOsFormat.shortDateTime(null))
    }

    @Test
    fun sanitizeApiValue_removesLineBreaks() {
        assertEquals("a b", RouterOsFormat.sanitizeApiValue("a\r\nb"))
    }
}

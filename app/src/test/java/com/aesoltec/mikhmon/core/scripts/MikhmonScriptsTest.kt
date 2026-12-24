package com.aesoltec.mikhmon.core.scripts

import org.junit.Assert.*
import org.junit.Test

class MikhmonScriptsTest {
    private fun fixture(name: String): String =
        requireNotNull(javaClass.getResourceAsStream("/php-scripts/$name.txt")).bufferedReader(Charsets.UTF_8).use { it.readText() }

    @Test fun loginMatchesPhpForEveryModeAndLock() {
        for (mode in listOf("0", "rem", "ntf", "remc", "ntfc")) {
            for (lock in listOf(false, true)) {
                val label = if (lock) "Enable" else "Disable"
                assertEquals("$mode / $label", fixture("login-$mode-$label"),
                    MikhmonScripts.onLogin("Office", mode, "100", "1d", "150", lock))
            }
        }
    }

    @Test fun monitorMatchesPhp() {
        assertEquals(fixture("monitor-remove"), MikhmonScripts.monitor("Office", "remove"))
        assertEquals(fixture("monitor-notice"), MikhmonScripts.monitor("Office", "set limit-uptime=1s"))
    }

    @Test fun rejectsUnsafeOrMissingValues() {
        assertThrows(IllegalArgumentException::class.java) { MikhmonScripts.onLogin("Office", "rem", "", "", "", false) }
        assertThrows(IllegalArgumentException::class.java) { MikhmonScripts.onLogin("bad\u0024name", "0", "", "", "", false) }
        assertThrows(IllegalArgumentException::class.java) { MikhmonScripts.onLogin("Office", "rem", "", "1d; bad", "", false) }
    }
}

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

    @Test fun legacyVersionsMatchTheirPhpSources() {
        for (version in listOf(ScriptVersion.V3, ScriptVersion.V7112)) {
            fun legacyFixture(name: String): String =
                requireNotNull(javaClass.getResourceAsStream("/php-scripts-${version.name}/$name.txt"))
                    .bufferedReader(Charsets.UTF_8).use { it.readText() }
            for (mode in listOf("0", "rem", "ntf", "remc", "ntfc")) {
                for (lock in listOf(false, true)) {
                    val label = if (lock) "Enable" else "Disable"
                    assertEquals(legacyFixture("login-$mode-$label"),
                        MikhmonScripts.onLogin("Office", mode, "100", "1d", "150", lock, version))
                }
            }
            assertEquals(legacyFixture("monitor-remove"), MikhmonScripts.monitor("Office", "remove", version))
            assertEquals(legacyFixture("monitor-notice"), MikhmonScripts.monitor("Office", "set limit-uptime=1s", version))
            assertEquals(version, MikhmonScripts.detect(MikhmonScripts.onLogin("Office", "rem", "100", "1d", "150", true, version)))
        }
    }

    @Test fun rejectsUnsafeOrMissingValues() {
        assertThrows(IllegalArgumentException::class.java) { MikhmonScripts.onLogin("Office", "rem", "", "", "", false) }
        assertThrows(IllegalArgumentException::class.java) { MikhmonScripts.onLogin("bad\u0024name", "0", "", "", "", false) }
        assertThrows(IllegalArgumentException::class.java) { MikhmonScripts.onLogin("Office", "rem", "", "1d; bad", "", false) }
    }
}

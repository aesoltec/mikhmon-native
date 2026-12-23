package com.aesoltec.mikhmon.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class VoucherCodeGeneratorTest {

    @Test
    fun vcMode_usernameEqualsPassword() {
        val (username, password) = VoucherCodeGenerator.build("vc", 4, "", "lower")
        assertEquals(username, password)
        assertEquals(4, username.length)
    }

    @Test
    fun vcMode_prefixIsPrependedToCode() {
        val (username, password) = VoucherCodeGenerator.build("vc", 4, "A", "lower")
        assertEquals(username, password)
        assertEquals(5, username.length)
        assertTrue(username.startsWith("A"))
    }

    @Test
    fun upMode_passwordIsNumericAndSameLength() {
        val (username, password) = VoucherCodeGenerator.build("up", 6, "", "upper")
        assertEquals(6, username.length)
        assertEquals(6, password.length)
        assertTrue(password.all { it in "23456789" })
    }

    @Test
    fun numCharset_producesNumericCodeInVcMode() {
        val (username, _) = VoucherCodeGenerator.build("vc", 5, "", "num")
        assertEquals(5, username.length)
        assertTrue(username.all { it in "23456789" })
    }
}

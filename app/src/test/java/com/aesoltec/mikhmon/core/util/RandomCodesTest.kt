package com.aesoltec.mikhmon.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RandomCodesTest {

    @Test
    fun generate_respectsLengthAndAlphabet() {
        val code = RandomCodes.generate(8, "num", Random(42))
        assertEquals(8, code.length)
        assertTrue(code.all { it in "23456789" })
    }

    @Test
    fun alphabet_setsMatchPhpGenerators() {
        assertEquals("23456789", RandomCodes.alphabet("num"))
        assertEquals("ABCDEFGHJKLMNPRSTUVWXYZ", RandomCodes.alphabet("upper"))
        assertEquals("abcdefghijkmnprstuvwxyz", RandomCodes.alphabet("lower"))
        assertTrue(RandomCodes.alphabet("mix2").contains('2'))
        assertTrue(RandomCodes.alphabet("mix2").contains('A'))
        assertTrue(RandomCodes.alphabet("mix2").contains('a'))
    }

    @Test
    fun generate_isDeterministicWithSeed() {
        assertEquals(
            RandomCodes.generate(6, "mix2", Random(7)),
            RandomCodes.generate(6, "mix2", Random(7)),
        )
    }
}

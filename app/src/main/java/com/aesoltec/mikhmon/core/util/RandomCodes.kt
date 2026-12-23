package com.aesoltec.mikhmon.core.util

import kotlin.random.Random

/**
 * Générateurs de codes de voucher identiques aux jeux de caractères du PHP
 * (randN, randUC, randLC, randULC, randNLC, randNUC, randNULC).
 */
object RandomCodes {

    private const val NUM = "23456789"
    private const val UPPER = "ABCDEFGHJKLMNPRSTUVWXYZ"
    private const val LOWER = "abcdefghijkmnprstuvwxyz"

    private val alphabets = mapOf(
        "num" to NUM,
        "upper" to UPPER,
        "lower" to LOWER,
        "upplow" to UPPER + LOWER,
        "upper_lower" to UPPER + LOWER,
        "mix" to NUM + LOWER,
        "mix1" to NUM + UPPER,
        "mix2" to NUM + UPPER + LOWER,
        "num_lower" to NUM + LOWER,
        "num_upper" to NUM + UPPER,
        "num_upper_lower" to NUM + UPPER + LOWER,
    )

    fun alphabet(type: String): String = alphabets[type] ?: alphabets.getValue("num_upper_lower")

    fun generate(length: Int, type: String = "num", random: Random = Random.Default): String {
        val charset = alphabet(type)
        return buildString(length) { repeat(length) { append(charset[random.nextInt(charset.length)]) } }
    }
}

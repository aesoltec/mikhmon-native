package com.aesoltec.mikhmon.core.util

/**
 * Génération des identifiants de voucher, portée de hotspot/generateuser.php.
 * Mode `up` : nom aléatoire, mot de passe numérique.
 * Mode `vc` : nom = mot de passe (code unique).
 */
object VoucherCodeGenerator {

    fun build(mode: String, length: Int, prefix: String, charset: String): Pair<String, String> {
        if (mode == "up") {
            val name = prefix + RandomCodes.generate(length, charset)
            val password = RandomCodes.generate(length, "num")
            return name to password
        }
        val suffix = when (length) {
            3 -> 1; 4, 5 -> 2; 6, 7 -> 3; else -> 4
        }
        val name = when (charset) {
            "lower", "upper", "upplow" ->
                prefix + RandomCodes.generate(length - suffix, charset) + RandomCodes.generate(suffix, "num")
            "num" -> prefix + RandomCodes.generate(length, "num")
            else -> prefix + RandomCodes.generate(length, charset)
        }
        return name to name
    }
}

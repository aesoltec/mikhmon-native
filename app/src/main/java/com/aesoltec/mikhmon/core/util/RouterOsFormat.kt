package com.aesoltec.mikhmon.core.util

import kotlin.math.abs

/**
 * Formatage des valeurs RouterOS (durées, octets, horodatages), équivalent
 * des helpers formatDTM / formatInterval / formatBytes du code PHP.
 */
object RouterOsFormat {

    /** Convertit "1w2d3h4m5s" en secondes. Retourne null si non reconnu. */
    fun parseDuration(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        val regex = Regex("(\\d+)([wdhms])")
        val matches = regex.findAll(value).toList()
        if (matches.isEmpty()) return value.toLongOrNull()?.let { if (value.all { c -> c.isDigit() }) it else null }
        var total = 0L
        matches.forEach { match ->
            val amount = match.groupValues[1].toLong()
            total += when (match.groupValues[2]) {
                "w" -> amount * 7 * 24 * 3600
                "d" -> amount * 24 * 3600
                "h" -> amount * 3600
                "m" -> amount * 60
                else -> amount
            }
        }
        return total
    }

    /** Formate une durée RouterOS en texte lisible, ex. "1d 2h 3m". */
    fun humanDuration(value: String?, keepSeconds: Boolean = true): String {
        val seconds = parseDuration(value) ?: return value ?: ""
        return formatSeconds(seconds, keepSeconds)
    }

    fun formatSeconds(totalSeconds: Long, keepSeconds: Boolean = true): String {
        if (totalSeconds <= 0) return if (keepSeconds) "00s" else "0m"
        val weeks = totalSeconds / (7 * 24 * 3600); var rest = totalSeconds % (7 * 24 * 3600)
        val days = rest / (24 * 3600); rest %= 24 * 3600
        val hours = rest / 3600; rest %= 3600
        val minutes = rest / 60
        val seconds = rest % 60
        return buildString {
            if (weeks > 0) append("${weeks}w ")
            if (days > 0) append("${days}d ")
            if (hours > 0) append("${hours}h ")
            if (minutes > 0) append("${minutes}m ")
            if (keepSeconds && (seconds > 0 || isEmpty())) append("%02ds".format(seconds))
        }.trim()
    }

    /** "172800" secondes ou "2d" → "2 jours" via la clé de langue fournie. */
    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        var value = bytes.toDouble()
        val units = listOf("KB", "MB", "GB", "TB", "PB")
        var unit = 0
        while (value >= 1024 && unit < units.lastIndex) {
            value /= 1024; unit++
        }
        return String.format(java.util.Locale.US, "%.1f %s", value, units[(unit - 1).coerceAtLeast(0)])
    }

    fun formatBytes(value: String?): String = value?.toLongOrNull()?.let { formatBytes(it) } ?: value.orEmpty()

    /** "dec/23/2026 10:20:30" (format RouterOS) → "23/12/2026 10:20". */
    fun shortDateTime(value: String?): String {
        if (value.isNullOrBlank()) return ""
        val months = mapOf(
            "jan" to "01", "feb" to "02", "mar" to "03", "apr" to "04", "may" to "05", "jun" to "06",
            "jul" to "07", "aug" to "08", "sep" to "09", "oct" to "10", "nov" to "11", "dec" to "12",
        )
        val match = Regex("([a-z]{3})/(\\d{2})/(\\d{4}) (\\d{2}:\\d{2})(:\\d{2})?", RegexOption.IGNORE_CASE)
            .find(value) ?: return value
        val (month, day, year, time) = match.destructured
        val mm = months[month.lowercase()] ?: return value
        return "$day/$mm/$year $time"
    }

    /** Normalise un prix saisi ("Rp 10.000", "1.500,50", "1,500") en valeur numérique. */
    fun parsePrice(raw: String): Long {
        val cleaned = raw.filter { it.isDigit() || it == ',' || it == '.' }
        if (cleaned.isEmpty()) return 0
        val lastComma = cleaned.lastIndexOf(',')
        val lastDot = cleaned.lastIndexOf('.')
        val decimalSeparator: Char? = when {
            lastComma >= 0 && lastDot >= 0 -> if (lastComma > lastDot) ',' else '.'
            lastComma >= 0 -> if (cleaned.length - lastComma - 1 in 1..2) ',' else null
            lastDot >= 0 -> if (cleaned.length - lastDot - 1 in 1..2) '.' else null
            else -> null
        }
        val decimalIndex = when (decimalSeparator) {
            ',' -> lastComma
            '.' -> lastDot
            else -> -1
        }
        val normalized = buildString {
            cleaned.forEachIndexed { index, ch ->
                when {
                    ch.isDigit() -> append(ch)
                    index == decimalIndex -> append('.')
                }
            }
        }
        return normalized.toDoubleOrNull()?.let { abs(it).toLong() } ?: 0
    }

    /** Nettoie une valeur pour l'injecter comme mot API (pas de saut de ligne). */
    fun sanitizeApiValue(value: String): String =
        value.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ')
}

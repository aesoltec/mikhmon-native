package com.aesoltec.mikhmon.domain

/**
 * Une ligne du rapport de ventes Mikhmon, stockée côté RouterOS sous forme de script:
 * name = "<date>-|-<heure>-|-<user>-|-<prix>-|-<adresse>-|-<mac>-|-<validité>-|-<profil>-|-<commentaire>"
 * owner = "<mois><année>", source = "<date>", comment = "mikhmon".
 */
data class SaleRecord(
    val id: String,
    val date: String,
    val time: String,
    val user: String,
    val price: java.math.BigDecimal,
    val address: String,
    val mac: String,
    val validity: String,
    val profile: String,
    val comment: String,
    val owner: String,
) {
    companion object {
        fun fromRow(row: Map<String, String>): SaleRecord? {
            val id = row[".id"] ?: return null
            val name = row["name"].orEmpty()
            val parts = name.split("-|-")
            if (parts.size < 3) {
                return SaleRecord(id, "", "", name, java.math.BigDecimal.ZERO, "", "", "", "", "", row["owner"].orEmpty())
            }
            return SaleRecord(
                id = id,
                date = parts.getOrElse(0) { "" },
                time = parts.getOrElse(1) { "" },
                user = parts.getOrElse(2) { "" },
                price = parts.getOrElse(3) { "0" }.toBigDecimalOrNull() ?: java.math.BigDecimal.ZERO,
                address = parts.getOrElse(4) { "" },
                mac = parts.getOrElse(5) { "" },
                validity = parts.getOrElse(6) { "" },
                profile = parts.getOrElse(7) { "" },
                comment = if (parts.size > 8) parts.drop(8).joinToString("-|-") else "",
                owner = row["owner"].orEmpty(),
            )
        }
    }
}

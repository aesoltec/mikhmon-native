package com.aesoltec.mikhmon.core.scripts

/** Render the PHP-compatible RouterOS templates with validated profile parameters. */
object MikhmonScripts {
    private val token = Regex("@@([A-Z]+)@@")

    private fun render(template: String, values: Map<String, String>): String =
        token.replace(template) { match -> values.getValue(match.groupValues[1]) }

    fun onLogin(name: String, mode: String, price: String, validity: String, selling: String, lock: Boolean): String {
        require(mode in setOf("0", "rem", "ntf", "remc", "ntfc")) { "Mode d'expiration invalide" }
        require(name.isNotBlank() && name.none { it == '"' || it == '\\' || it == '$' || it.isISOControl() }) {
            "Le nom du profil contient un caractère incompatible avec le script"
        }
        require(price.isEmpty() || price.matches(Regex("[0-9]+(\\.[0-9]+)?"))) { "Prix invalide" }
        require(selling.isEmpty() || selling.matches(Regex("[0-9]+(\\.[0-9]+)?"))) { "Prix de vente invalide" }
        require(validity.isEmpty() || validity.matches(Regex("[0-9a-zA-Z:. -]+"))) { "Durée de validité invalide" }
        require(mode == "0" || validity.isNotBlank()) { "La validité est requise pour ce mode" }
        val values = mapOf(
            "NAME" to name, "MODE" to mode, "PRICE" to price.ifBlank { "0" },
            "SELLING" to selling.ifBlank { "0" }, "VALIDITY" to validity,
            "LOCKLABEL" to if (lock) "Enable" else "Disable",
            "LOCK" to if (lock) PhpScriptTemplates.LOCK else "",
        )
        val lockScript = values.getValue("LOCK")
        if (mode == "0") return render(PhpScriptTemplates.NO_EXPIRY, values)
        val base = render(PhpScriptTemplates.BASE, values)
        val record = if (mode == "remc" || mode == "ntfc") render(PhpScriptTemplates.RECORD, values) else ""
        return base + record + lockScript + "}}"
    }

    fun monitor(name: String, mode: String): String {
        require(name.isNotBlank() && name.none { it == '"' || it == '\\' || it == '$' || it.isISOControl() })
        require(mode == "remove" || mode == "set limit-uptime=1s")
        return render(PhpScriptTemplates.MONITOR, mapOf("NAME" to name, "ACTION" to mode))
    }
}

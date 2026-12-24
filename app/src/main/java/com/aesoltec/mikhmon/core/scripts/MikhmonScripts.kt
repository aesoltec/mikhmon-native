package com.aesoltec.mikhmon.core.scripts

enum class ScriptVersion(val label: String) {
    V3("Mikhmon v3"), V7112("Mikhmon v7.11.2"), V7135("Mikhmon v7.13.5")
}

/** Render the PHP-compatible RouterOS templates with validated profile parameters. */
object MikhmonScripts {
    private val token = Regex("@@([A-Z]+)@@")

    private fun render(template: String, values: Map<String, String>): String =
        token.replace(template) { match -> values.getValue(match.groupValues[1]) }

    fun onLogin(name: String, mode: String, price: String, validity: String, selling: String, lock: Boolean, version: ScriptVersion = ScriptVersion.V7135): String {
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
        val templates = when (version) {
            ScriptVersion.V3 -> listOf(PhpScriptTemplatesV3.BASE, PhpScriptTemplatesV3.RECORD, PhpScriptTemplatesV3.NO_EXPIRY)
            ScriptVersion.V7112 -> listOf(PhpScriptTemplatesV7112.BASE, PhpScriptTemplatesV7112.RECORD, PhpScriptTemplatesV7112.NO_EXPIRY)
            ScriptVersion.V7135 -> listOf(PhpScriptTemplates.BASE, PhpScriptTemplates.RECORD, PhpScriptTemplates.NO_EXPIRY)
        }
        val lockScript = values.getValue("LOCK")
        if (mode == "0") return render(templates[2], values)
        val base = render(templates[0], values)
        val record = if (mode == "remc" || mode == "ntfc") render(templates[1], values) else ""
        return base + record + lockScript + "}}"
    }

    fun detect(onLogin: String): ScriptVersion = when {
        onLogin.contains("arraybln") -> ScriptVersion.V7112
        onLogin.contains(":pick \$date 7 11") -> ScriptVersion.V3
        else -> ScriptVersion.V7135
    }

    fun monitor(name: String, mode: String, version: ScriptVersion = ScriptVersion.V7135): String {
        require(name.isNotBlank() && name.none { it == '"' || it == '\\' || it == '$' || it.isISOControl() })
        require(mode == "remove" || mode == "set limit-uptime=1s")
        val template = when (version) {
            ScriptVersion.V3 -> PhpScriptTemplatesV3.MONITOR
            ScriptVersion.V7112 -> PhpScriptTemplatesV7112.MONITOR
            ScriptVersion.V7135 -> PhpScriptTemplates.MONITOR
        }
        return render(template, mapOf("NAME" to name, "ACTION" to mode))
    }
}

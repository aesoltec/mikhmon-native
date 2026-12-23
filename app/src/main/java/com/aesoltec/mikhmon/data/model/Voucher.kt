package com.aesoltec.mikhmon.data.model

/** Templates de voucher repris de Mikhmon : standard, small et thermal. */
enum class VoucherTemplateKind(val key: String, val label: String) {
    DEFAULT("default", "Standard"),
    SMALL("small", "Small"),
    THERMAL("thermal", "Thermal");

    companion object {
        fun fromKey(key: String?): VoucherTemplateKind = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** Données affichées sur un voucher (équivalent des variables du template PHP). */
data class VoucherData(
    val hotspotName: String,
    val username: String,
    val password: String,
    val profile: String,
    val timeLimit: String,
    val dataLimit: String,
    val price: String,
    val validity: String,
    val comment: String,
    val dnsName: String,
    val number: Int,
    val qrRequested: Boolean = false,
) {
    /** `vc` : le nom est le code voucher (nom = mot de passe), sinon `up`. */
    val userMode: String get() = if (username == password) "vc" else "up"
    val qrPayload: String get() = "http://$dnsName/login?username=$username&password=$password"
}

/**
 * Configuration d'un gabarit de voucher, éditable dans l'application.
 * Adapte l'éditeur PHP: mêmes variables prises en charge, mais sans exécuter
 * de PHP arbitraire (seuls des champs et options contrôlés sont configurables).
 */
data class VoucherTemplateConfig(
    val kind: VoucherTemplateKind,
    val headerText: String = "",
    val footerText: String = "",
    val showLogo: Boolean = true,
    val showNumber: Boolean = true,
    val showBrandLine: Boolean = true,
    val showQr: Boolean = true,
    val showValidity: Boolean = true,
    val showTimeLimit: Boolean = true,
    val showDataLimit: Boolean = true,
    val showPrice: Boolean = true,
    val showLoginUrl: Boolean = true,
    val showComment: Boolean = false,
    val showProfile: Boolean = false,
) {
    companion object {
        fun defaults(kind: VoucherTemplateKind): VoucherTemplateConfig = when (kind) {
            VoucherTemplateKind.DEFAULT -> VoucherTemplateConfig(kind)
            VoucherTemplateKind.SMALL -> VoucherTemplateConfig(
                kind = kind,
                showLogo = false,
                showQr = false,
                showTimeLimit = false,
                showLoginUrl = false,
            )
            VoucherTemplateKind.THERMAL -> VoucherTemplateConfig(kind)
        }
    }
}

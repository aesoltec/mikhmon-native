package com.aesoltec.mikhmon.data.model

/**
 * Profil de connexion à un routeur MikroTik. Reprend les champs de session
 * de la configuration PHP Mikhmon (hôte, identifiants, hotspot, devise, ...).
 */
data class RouterProfile(
    val id: String,
    val name: String,
    val host: String,
    val port: Int = 8728,
    val useTls: Boolean = false,
    val allowInsecureTls: Boolean = false,
    val username: String,
    val password: String,
    val hotspotName: String = "",
    val dnsName: String = "",
    val currency: String = "CFA",
    val interfaceName: String = "",
    val infoLoginPage: String = "",
    /** Intervalle d'auto-refresh du dashboard et des actifs, en secondes (min 10 côté Mikhmon). */
    val reloadSeconds: Int = 10,
    /** 0 = désactivé. Sinon délai d'inactivité en minutes. */
    val idleTimeoutMinutes: Int = 60,
    val liveReportEnabled: Boolean = true,
)

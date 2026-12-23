package com.aesoltec.mikhmon.data

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Préférences applicatives non sensibles (langue, thème, accès administrateur Mikhmon).
 * Le mot de passe administrateur est stocké sous forme de hash salé, jamais en clair.
 */
class PreferencesRepository(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var language: String
        get() = prefs.getString(KEY_LANGUAGE, "en") ?: "en"
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value).apply()

    var theme: String
        get() = prefs.getString(KEY_THEME, "blue") ?: "blue"
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    var adminUsername: String
        get() = prefs.getString(KEY_ADMIN_USER, DEFAULT_ADMIN_USER) ?: DEFAULT_ADMIN_USER
        set(value) = prefs.edit().putString(KEY_ADMIN_USER, value).apply()

    var lastProfileId: String?
        get() = prefs.getString(KEY_LAST_PROFILE, null)
        set(value) = prefs.edit().putString(KEY_LAST_PROFILE, value).apply()

    var sessionTimeoutMinutes: Int
        get() = prefs.getInt(KEY_SESSION_TIMEOUT, 60)
        set(value) = prefs.edit().putInt(KEY_SESSION_TIMEOUT, value).apply()

    /** Le hash par défaut correspond au compte Mikhmon d'origine: mikhmon / icel. */
    fun verifyAdminPassword(password: String): Boolean {
        val salt = prefs.getString(KEY_ADMIN_SALT, null)
        val hash = prefs.getString(KEY_ADMIN_HASH, null)
        if (salt == null || hash == null) return password == DEFAULT_ADMIN_PASSWORD
        return hashPassword(password, salt) == hash
    }

    fun setAdminPassword(password: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHex()
        prefs.edit().putString(KEY_ADMIN_SALT, salt).putString(KEY_ADMIN_HASH, hashPassword(password, salt)).apply()
    }

    private fun hashPassword(password: String, salt: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest((salt + password).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }

    private companion object {
        const val PREFS_NAME = "mikhmon_prefs"
        const val KEY_LANGUAGE = "language"
        const val KEY_THEME = "theme"
        const val KEY_ADMIN_USER = "admin_user"
        const val KEY_ADMIN_HASH = "admin_hash"
        const val KEY_ADMIN_SALT = "admin_salt"
        const val KEY_LAST_PROFILE = "last_profile"
        const val KEY_SESSION_TIMEOUT = "session_timeout"
        const val DEFAULT_ADMIN_USER = "mikhmon"
        const val DEFAULT_ADMIN_PASSWORD = "1234"
    }
}

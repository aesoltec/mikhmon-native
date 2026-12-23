package com.aesoltec.mikhmon.data

import com.aesoltec.mikhmon.core.security.SecureStore
import com.aesoltec.mikhmon.data.model.RouterProfile
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistance des profils de routeurs. La liste complète est sérialisée en JSON
 * puis chiffrée par [SecureStore]: les mots de passe ne touchent jamais le disque en clair.
 */
class RouterProfileRepository(private val secureStore: SecureStore) {

    @Synchronized
    fun loadAll(): List<RouterProfile> {
        val raw = secureStore.getString(KEY) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { index -> array.getJSONObject(index).toProfile() }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun saveAll(profiles: List<RouterProfile>) {
        val array = JSONArray()
        profiles.forEach { array.put(it.toJson()) }
        secureStore.putString(KEY, array.toString())
    }

    @Synchronized
    fun upsert(profile: RouterProfile) {
        val profiles = loadAll().toMutableList()
        val index = profiles.indexOfFirst { it.id == profile.id }
        if (index >= 0) profiles[index] = profile else profiles += profile
        saveAll(profiles)
    }

    @Synchronized
    fun delete(id: String) {
        saveAll(loadAll().filterNot { it.id == id })
    }

    @Synchronized
    fun find(id: String?): RouterProfile? = loadAll().firstOrNull { it.id == id }

    private fun RouterProfile.toJson() = JSONObject().apply {
        put("id", id); put("name", name); put("host", host); put("port", port)
        put("useTls", useTls); put("allowInsecureTls", allowInsecureTls)
        put("username", username); put("password", password)
        put("hotspotName", hotspotName); put("dnsName", dnsName); put("currency", currency)
        put("interfaceName", interfaceName); put("infoLoginPage", infoLoginPage)
        put("reloadSeconds", reloadSeconds)
        put("idleTimeoutMinutes", idleTimeoutMinutes); put("liveReportEnabled", liveReportEnabled)
    }

    private fun JSONObject.toProfile() = RouterProfile(
        id = getString("id"), name = getString("name"), host = getString("host"),
        port = optInt("port", 8728), useTls = optBoolean("useTls", false),
        allowInsecureTls = optBoolean("allowInsecureTls", false),
        username = optString("username"), password = optString("password"),
        hotspotName = optString("hotspotName"), dnsName = optString("dnsName"),
        currency = optString("currency", "CFA"), interfaceName = optString("interfaceName"),
        infoLoginPage = optString("infoLoginPage"),
        reloadSeconds = optInt("reloadSeconds", 10),
        idleTimeoutMinutes = optInt("idleTimeoutMinutes", 60),
        liveReportEnabled = optBoolean("liveReportEnabled", true),
    )

    private companion object { const val KEY = "router_profiles" }
}

package com.aesoltec.mikhmon.ui.i18n

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import org.json.JSONObject

/**
 * Traductions portées depuis les fichiers de langue PHP de Mikhmon
 * (en, es, fr, id, tl, tr), converties en JSON par tools/convert_langs.py.
 */
class LangRepository(context: Context) {

    private val appContext = context.applicationContext
    private val cache = mutableMapOf<String, Map<String, String>>()

    val availableLanguages: List<Language> = listOf(
        Language("en", "English"),
        Language("es", "Español"),
        Language("fr", "Français"),
        Language("id", "Indonesia"),
        Language("tl", "Tagalog"),
        Language("tr", "Türkçe"),
    )

    fun strings(language: String): Map<String, String> = cache.getOrPut(language) {
        load("en") + load(language)
    }

    fun translate(language: String, key: String, fallback: String? = null): String {
        val map = strings(language)
        return map[key] ?: fallback ?: key
    }

    private fun load(language: String): Map<String, String> = runCatching {
        val id = appContext.resources.getIdentifier("lang_$language", "raw", appContext.packageName)
        if (id == 0) return@runCatching emptyMap<String, String>()
        val json = JSONObject(appContext.resources.openRawResource(id).bufferedReader().use { it.readText() })
        buildMap {
            json.keys().forEach { key -> put(key, json.optString(key)) }
        }
    }.getOrDefault(emptyMap())

    data class Language(val code: String, val label: String)
}

val LocalLang = staticCompositionLocalOf<LangRepository> { error("LangRepository absent") }
val LocalLanguage = staticCompositionLocalOf { "en" }

/** Traduction utilisable dans n'importe quel composable. */
@androidx.compose.runtime.Composable
fun t(key: String, fallback: String? = null): String =
    LocalLang.current.translate(LocalLanguage.current, key, fallback)

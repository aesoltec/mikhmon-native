package com.aesoltec.mikhmon.data

import android.content.Context
import com.aesoltec.mikhmon.data.model.VoucherTemplateConfig
import com.aesoltec.mikhmon.data.model.VoucherTemplateKind
import org.json.JSONObject

/**
 * Persistance des gabarits de vouchers édités dans l'application.
 * Remplace les fichiers PHP `voucher/template*.php` par une configuration contrôlée.
 */
class VoucherTemplateStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(kind: VoucherTemplateKind): VoucherTemplateConfig {
        val raw = prefs.getString(key(kind), null) ?: return VoucherTemplateConfig.defaults(kind)
        return runCatching { fromJson(kind, JSONObject(raw)) }.getOrDefault(VoucherTemplateConfig.defaults(kind))
    }

    fun save(config: VoucherTemplateConfig) {
        prefs.edit().putString(key(config.kind), toJson(config).toString()).apply()
    }

    fun reset(kind: VoucherTemplateKind) {
        prefs.edit().remove(key(kind)).apply()
    }

    private fun key(kind: VoucherTemplateKind) = "template_${kind.key}"

    private fun toJson(config: VoucherTemplateConfig) = JSONObject().apply {
        put("headerText", config.headerText)
        put("footerText", config.footerText)
        put("showLogo", config.showLogo)
        put("showNumber", config.showNumber)
        put("showBrandLine", config.showBrandLine)
        put("showQr", config.showQr)
        put("showValidity", config.showValidity)
        put("showTimeLimit", config.showTimeLimit)
        put("showDataLimit", config.showDataLimit)
        put("showPrice", config.showPrice)
        put("showLoginUrl", config.showLoginUrl)
        put("showComment", config.showComment)
        put("showProfile", config.showProfile)
    }

    private fun fromJson(kind: VoucherTemplateKind, json: JSONObject): VoucherTemplateConfig {
        val defaults = VoucherTemplateConfig.defaults(kind)
        return VoucherTemplateConfig(
            kind = kind,
            headerText = json.optString("headerText", defaults.headerText),
            footerText = json.optString("footerText", defaults.footerText),
            showLogo = json.optBoolean("showLogo", defaults.showLogo),
            showNumber = json.optBoolean("showNumber", defaults.showNumber),
            showBrandLine = json.optBoolean("showBrandLine", defaults.showBrandLine),
            showQr = json.optBoolean("showQr", defaults.showQr),
            showValidity = json.optBoolean("showValidity", defaults.showValidity),
            showTimeLimit = json.optBoolean("showTimeLimit", defaults.showTimeLimit),
            showDataLimit = json.optBoolean("showDataLimit", defaults.showDataLimit),
            showPrice = json.optBoolean("showPrice", defaults.showPrice),
            showLoginUrl = json.optBoolean("showLoginUrl", defaults.showLoginUrl),
            showComment = json.optBoolean("showComment", defaults.showComment),
            showProfile = json.optBoolean("showProfile", defaults.showProfile),
        )
    }

    private companion object { const val PREFS_NAME = "mikhmon_voucher_templates" }
}

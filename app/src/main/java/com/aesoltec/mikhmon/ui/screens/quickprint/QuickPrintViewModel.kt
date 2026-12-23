package com.aesoltec.mikhmon.ui.screens.quickprint

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aesoltec.mikhmon.core.util.VoucherCodeGenerator
import com.aesoltec.mikhmon.domain.RouterSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

/**
 * Package Quick Print stocké dans un script RouterOS (commentaire QuickPrintMikhmon).
 * Source: #name#server#usermode#length#prefix#char#profile#timelimit#datalimit#comment#validity#price_sprice#lock
 */
data class QuickPrintPackage(
    val id: String,
    val name: String,
    val server: String = "all",
    val mode: String = "vc",
    val length: Int = 4,
    val prefix: String = "",
    val charset: String = "lower",
    val profile: String = "",
    val timeLimit: String = "",
    val dataLimitBytes: Long = 0,
    val comment: String = "",
    val validity: String = "",
    val price: String = "",
    val sellingPrice: String = "",
    val lock: String = "",
) {
    val scriptName: String get() = "Quick_Print_$name"

    fun toSource(): String = listOf(
        "", name, server, mode, "$length", prefix, charset, profile, timeLimit,
        "$dataLimitBytes", comment, validity, "${price}_${sellingPrice}", lock,
    ).joinToString("#")

    companion object {
        fun fromRow(row: Map<String, String>): QuickPrintPackage? {
            val id = row[".id"] ?: return null
            val parts = row["source"].orEmpty().split("#")
            if (parts.size < 8 || parts[1].isBlank()) return null
            val prices = parts.getOrElse(12) { "" }.split("!", "_")
            return QuickPrintPackage(
                id = id,
                name = parts.getOrElse(1) { "" },
                server = parts.getOrElse(2) { "all" }.ifBlank { "all" },
                mode = parts.getOrElse(3) { "vc" }.ifBlank { "vc" },
                length = parts.getOrElse(4) { "4" }.toIntOrNull() ?: 4,
                prefix = parts.getOrElse(5) { "" },
                charset = parts.getOrElse(6) { "lower" }.ifBlank { "lower" },
                profile = parts.getOrElse(7) { "" },
                timeLimit = parts.getOrElse(8) { "" },
                dataLimitBytes = parts.getOrElse(9) { "0" }.toLongOrNull() ?: 0,
                comment = parts.getOrElse(10) { "" },
                validity = parts.getOrElse(11) { "" },
                price = prices.getOrElse(0) { "" },
                sellingPrice = prices.getOrElse(1) { "" },
                lock = parts.getOrElse(13) { "" },
            )
        }
    }
}

data class QuickGenerated(val username: String, val password: String, val packageRef: QuickPrintPackage)

/** Quick Print: packages en scripts RouterOS, génération d'un voucher en un clic. */
class QuickPrintViewModel(private val session: RouterSessionManager) : ViewModel() {

    data class UiState(
        val loading: Boolean = false,
        val packages: List<QuickPrintPackage> = emptyList(),
        val servers: List<String> = emptyList(),
        val profiles: List<String> = emptyList(),
        val draft: QuickPrintPackage? = null,
        val saving: Boolean = false,
        val generated: QuickGenerated? = null,
        val error: String? = null,
        val message: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                val scripts = session.command("/system/script/print", "?comment=QuickPrintMikhmon")
                val servers = session.command("/ip/hotspot/print").mapNotNull { it["name"] }
                val profiles = session.command("/ip/hotspot/user/profile/print").mapNotNull { it["name"] }
                _state.value = _state.value.copy(
                    loading = false,
                    packages = scripts.mapNotNull { QuickPrintPackage.fromRow(it) },
                    servers = servers, profiles = profiles,
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    fun openAdd() {
        _state.value = _state.value.copy(draft = QuickPrintPackage(id = "", name = ""), error = null, message = null)
    }

    fun openEdit(packageRow: QuickPrintPackage) {
        _state.value = _state.value.copy(draft = packageRow, error = null, message = null)
    }

    fun closeDraft() {
        _state.value = _state.value.copy(draft = null)
    }

    fun save(draft: QuickPrintPackage) {
        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, error = null)
            try {
                val name = draft.name.trim().replace(Regex("\\s+"), "-")
                require(name.isNotBlank()) { "Le nom du package est requis" }
                // Comme le PHP, validité/prix/lock sont lus depuis le script on-login du profil.
                val profileRow = session.command("/ip/hotspot/user/profile/print", "?name=${draft.profile}").firstOrNull()
                val onLogin = profileRow?.get("on-login").orEmpty()
                val parts = onLogin.split(",")
                val enriched = draft.copy(
                    name = name,
                    validity = parts.getOrElse(3) { draft.validity },
                    price = parts.getOrElse(2) { draft.price },
                    sellingPrice = parts.getOrElse(4) { draft.sellingPrice },
                    lock = if (onLogin.contains("mac-address")) "Enable" else "Disable",
                )
                val source = enriched.toSource()
                if (draft.id.isNullOrBlank()) {
                    session.command("/system/script/add", "=name=Quick_Print_$name", "=source=$source", "=comment=QuickPrintMikhmon")
                } else {
                    session.command("/system/script/set", "=.id=${draft.id}", "=name=Quick_Print_$name", "=source=$source", "=comment=QuickPrintMikhmon")
                }
                _state.value = _state.value.copy(saving = false, draft = null, message = "Package enregistré")
                load()
            } catch (e: Exception) {
                _state.value = _state.value.copy(saving = false, error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    fun delete(packageRow: QuickPrintPackage) {
        viewModelScope.launch {
            try {
                session.command("/system/script/remove", "=.id=${packageRow.id}")
                _state.value = _state.value.copy(message = "Package supprimé")
                load()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    /** Crée un utilisateur depuis le package; l'écran propose ensuite l'impression. */
    fun generateOne(packageRow: QuickPrintPackage) {
        viewModelScope.launch {
            _state.value = _state.value.copy(error = null, message = null, generated = null)
            try {
                val (username, password) = VoucherCodeGenerator.build(
                    packageRow.mode, packageRow.length, packageRow.prefix, packageRow.charset,
                )
                val batchComment = "${packageRow.mode}-${Random.nextInt(100, 1000)}-${
                    SimpleDateFormat("MM.dd.yy", Locale.US).format(Date())
                }-${packageRow.comment}"
                session.command(
                    "/ip/hotspot/user/add",
                    "=server=${packageRow.server}",
                    "=name=$username",
                    "=password=$password",
                    "=profile=${packageRow.profile}",
                    "=limit-uptime=${packageRow.timeLimit.ifBlank { "0" }}",
                    "=limit-bytes-total=${packageRow.dataLimitBytes}",
                    "=comment=$batchComment",
                )
                _state.value = _state.value.copy(
                    generated = QuickGenerated(username, password, packageRow),
                    message = "Voucher $username créé",
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    fun clearGenerated() {
        _state.value = _state.value.copy(generated = null)
    }

    companion object {
        fun factory(session: RouterSessionManager) = viewModelFactory {
            initializer { QuickPrintViewModel(session) }
        }
    }
}

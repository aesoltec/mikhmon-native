package com.aesoltec.mikhmon.ui.screens.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aesoltec.mikhmon.core.scripts.ScriptVersion
import com.aesoltec.mikhmon.core.scripts.MikhmonScripts
import com.aesoltec.mikhmon.domain.RouterSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Brouillon d'édition d'un profil utilisateur Hotspot (adduserprofile.php / userprofilebyname.php). */
data class ProfileDraft(
    val id: String? = null,
    val name: String = "",
    val addressPool: String = "none",
    val sharedUsers: String = "1",
    val rateLimit: String = "",
    val expMode: String = "0",
    val validity: String = "",
    val price: String = "",
    val sellingPrice: String = "",
    val lockUser: Boolean = false,
    val parentQueue: String = "none",
    val onLogin: String = "",
    val scriptVersion: ScriptVersion = ScriptVersion.V7135,
) {
    val isEdit: Boolean get() = id != null
}

/**
 * Portage de la logique des profils Hotspot: génération du script `on-login`
 * (expiration, prix, validité, verrouillage MAC, enregistrement des ventes)
 * et du scheduler de surveillance « Monitor Profile ».
 */
class HotspotProfilesViewModel(private val session: RouterSessionManager) : ViewModel() {

    data class UiState(
        val loading: Boolean = false,
        val profiles: List<Map<String, String>> = emptyList(),
        val pools: List<String> = emptyList(),
        val queues: List<String> = emptyList(),
        val draft: ProfileDraft? = null,
        val saving: Boolean = false,
        val error: String? = null,
        val message: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                val profiles = session.command("/ip/hotspot/user/profile/print")
                val pools = session.command("/ip/pool/print").mapNotNull { it["name"] }
                val queues = session.command("/queue/simple/print", "?dynamic=false").mapNotNull { it["name"] }
                _state.value = _state.value.copy(loading = false, profiles = profiles, pools = pools, queues = queues)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    fun openAdd() {
        _state.value = _state.value.copy(draft = ProfileDraft(), error = null, message = null)
    }

    fun openEdit(row: Map<String, String>) {
        val onLogin = row["on-login"].orEmpty()
        val parts = onLogin.split(",")
        val expMode = when {
            onLogin.contains(",rem,") -> "rem"
            onLogin.contains(",ntf,") -> "ntf"
            onLogin.contains(",remc,") -> "remc"
            onLogin.contains(",ntfc,") -> "ntfc"
            onLogin.contains(",0,") || onLogin.contains(",,") -> "0"
            else -> "0"
        }
        val draft = ProfileDraft(
            id = row[".id"],
            name = row["name"].orEmpty(),
            addressPool = row["address-pool"]?.takeIf { it.isNotBlank() } ?: "none",
            sharedUsers = row["shared-users"]?.takeIf { it.isNotBlank() } ?: "1",
            rateLimit = row["rate-limit"].orEmpty(),
            expMode = expMode,
            validity = parts.getOrNull(3).orEmpty(),
            price = parts.getOrNull(2).orEmpty(),
            sellingPrice = parts.getOrNull(4).orEmpty(),
            lockUser = parts.getOrNull(6) == "Enable" || onLogin.contains("mac-address"),
            parentQueue = row["parent-queue"]?.takeIf { it.isNotBlank() } ?: "none",
            onLogin = onLogin,
            scriptVersion = MikhmonScripts.detect(onLogin),
        )
        _state.value = _state.value.copy(draft = draft, error = null, message = null)
    }

    fun closeDraft() {
        _state.value = _state.value.copy(draft = null)
    }

    fun save(draft: ProfileDraft) {
        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, error = null)
            try {
                val name = draft.name.trim().replace(Regex("\\s+"), "-")
                require(name.isNotBlank()) { "Le nom du profil est requis" }
                val onLogin = buildOnLogin(draft.copy(name = name))
                // Check scheduler ownership before changing the profile.
                val targetScheduler = session.command("/system/scheduler/print", "?name=$name").firstOrNull()
                if (draft.expMode != "0" && targetScheduler != null &&
                    targetScheduler["comment"] != "Monitor Profile $name") {
                    error("Un scheduler non géré porte déjà ce nom. Renommez-le avant de continuer.")
                }
                val words = mutableListOf(
                    "=name=$name",
                    "=address-pool=${draft.addressPool}",
                    "=rate-limit=${draft.rateLimit}",
                    "=shared-users=${draft.sharedUsers}",
                    "=status-autorefresh=1m",
                    "=on-login=$onLogin",
                    "=parent-queue=${draft.parentQueue}",
                )
                if (draft.id == null) {
                    session.command(listOf("/ip/hotspot/user/profile/add") + words)
                } else {
                    session.command(listOf("/ip/hotspot/user/profile/set", "=.id=${draft.id}") + words)
                }
                try {
                    updateMonitorScheduler(name, draft)
                    if (draft.id != null) {
                        val oldName = _state.value.profiles.firstOrNull { it[".id"] == draft.id }?.get("name")
                        if (oldName != null && oldName != name) removeOwnedMonitor(oldName)
                    }
                } catch (e: Exception) {
                    load()
                    throw IllegalStateException("Profil enregistré, mais le scheduler doit être vérifié : ${e.message}", e)
                }
                _state.value = _state.value.copy(saving = false, draft = null, message = "Profil enregistré")
                load()
            } catch (e: Exception) {
                _state.value = _state.value.copy(saving = false, error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    private suspend fun updateMonitorScheduler(name: String, draft: ProfileDraft) {
        val existing = session.command("/system/scheduler/print", "?name=$name")
            .firstOrNull { it["comment"] == "Monitor Profile $name" }?.get(".id")
        if (draft.expMode == "0") {
            existing?.let { session.command("/system/scheduler/remove", "=.id=$it") }
            return
        }
        val mode = if (draft.expMode == "rem" || draft.expMode == "remc") "remove" else "set limit-uptime=1s"
        val monitorScript = MikhmonScripts.monitor(name, mode, draft.scriptVersion)
        val startTime = "0${Random.nextInt(1, 6)}:${Random.nextInt(10, 60)}:${Random.nextInt(10, 60)}"
        val interval = "00:02:${Random.nextInt(10, 60)}"
        val words = mutableListOf(
            "=name=$name", "=start-time=$startTime", "=interval=$interval",
            "=on-event=$monitorScript", "=disabled=no", "=comment=Monitor Profile $name",
        )
        if (existing == null) {
            session.command(listOf("/system/scheduler/add") + words)
        } else {
            session.command(listOf("/system/scheduler/set", "=.id=$existing") + words)
        }
    }

    private suspend fun removeOwnedMonitor(name: String) {
        session.command("/system/scheduler/print", "?name=$name")
            .filter { it["comment"] == "Monitor Profile $name" }
            .mapNotNull { it[".id"] }
            .forEach { session.command("/system/scheduler/remove", "=.id=$it") }
    }

    fun remove(row: Map<String, String>) {
        viewModelScope.launch {
            try {
                val name = row["name"].orEmpty()
                if (name.isNotBlank()) {
                    removeOwnedMonitor(name)
                }
                row[".id"]?.let { session.command("/ip/hotspot/user/profile/remove", "=.id=$it") }
                _state.value = _state.value.copy(message = "Profil supprimé")
                load()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    companion object {

        fun buildOnLogin(draft: ProfileDraft): String = MikhmonScripts.onLogin(
            draft.name, draft.expMode, draft.price, draft.validity, draft.sellingPrice, draft.lockUser, draft.scriptVersion,
        )

        fun buildMonitorScript(profileName: String, mode: String): String =
            MikhmonScripts.monitor(profileName, mode)

        fun factory(session: RouterSessionManager) = viewModelFactory {
            initializer { HotspotProfilesViewModel(session) }
        }
    }
}

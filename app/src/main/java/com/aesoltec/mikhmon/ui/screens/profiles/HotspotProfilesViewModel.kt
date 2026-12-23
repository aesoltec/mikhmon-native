package com.aesoltec.mikhmon.ui.screens.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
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
            lockUser = onLogin.contains("mac-address"),
            parentQueue = row["parent-queue"]?.takeIf { it.isNotBlank() } ?: "none",
            onLogin = onLogin,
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
                updateMonitorScheduler(name, draft)
                _state.value = _state.value.copy(saving = false, draft = null, message = "Profil enregistré")
                load()
            } catch (e: Exception) {
                _state.value = _state.value.copy(saving = false, error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    private suspend fun updateMonitorScheduler(name: String, draft: ProfileDraft) {
        val existing = session.command("/system/scheduler/print", "?name=$name").firstOrNull()?.get(".id")
        if (draft.expMode == "0") {
            existing?.let { session.command("/system/scheduler/remove", "=.id=$it") }
            return
        }
        val mode = if (draft.expMode == "rem" || draft.expMode == "remc") "remove" else "set limit-uptime=1s"
        val monitorScript = buildMonitorScript(name, mode)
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

    fun remove(row: Map<String, String>) {
        viewModelScope.launch {
            try {
                val name = row["name"].orEmpty()
                if (name.isNotBlank()) {
                    session.command("/system/scheduler/print", "?name=$name").mapNotNull { it[".id"] }
                        .forEach { session.command("/system/scheduler/remove", "=.id=$it") }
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

        /** Remplace le marqueur « par le signe dollar RouterOS dans les scripts bruts. */
        private fun String.ros() = replace('«', '$')

        fun buildOnLogin(draft: ProfileDraft): String {
            val price = draft.price.ifBlank { "0" }
            val selling = draft.sellingPrice.ifBlank { "0" }
            val validity = draft.validity.trim()
            val lock = if (draft.lockUser) {
                """; [:local mac «"mac-address"; /ip hotspot user set mac-address=«mac [find where name=«user]]""".ros()
            } else ""
            val record = """; :local mac «"mac-address"; :local time [/system clock get time ]; /system script add name="«date-|-«time-|-«user-|-$price-|-«address-|-«mac-|-$validity-|-${draft.name}-|-«comment" owner="«month«year" source="«date" comment="mikhmon"""".ros()

            val base = """:put (",${draft.expMode},$price,$validity,$selling,,$lock,"); {:local comment [ /ip hotspot user get [/ip hotspot user find where name="«user"] comment]; :local ucode [:pic «comment 0 2]; :if («ucode = "vc" or «ucode = "up" or «comment = "") do={ :local date [ /system clock get date ];:local year [ :pick «date 0 4 ];:local month [ :pick «date 5 7 ]; /sys sch add name="«user" disable=no start-date=«date interval="$validity"; :delay 5s; :local exp [ /sys sch get [ /sys sch find where name="«user" ] next-run]; :local getxp [len «exp]; :if («getxp = 15) do={:local d [:pic «exp 0 6];:local t [:pic «exp 7 16];:local s ("/");:local exp ("«d«s«year «t"); /ip hotspot user set comment="«exp" [find where name="«user"];}; :if («getxp = 8) do={ /ip hotspot user set comment="«date «exp" [find where name="«user"];}; :if («getxp > 15) do={ /ip hotspot user set comment="«exp" [find where name="«user"];};:delay 5s; /sys sch remove [find where name="«user"]"""

            return when (draft.expMode) {
                "rem" -> (base + lock + "}}").ros()
                "ntf" -> (base + lock + "}}").ros()
                "remc" -> (base + record + lock + "}}").ros()
                "ntfc" -> (base + record + lock + "}}").ros()
                "0" -> if (price.isNotBlank()) """:put (",,$price,,,noexp,$lock,")$lock""".ros() else ""
                else -> ""
            }
        }

        /** Script du scheduler de surveillance d'expiration (process côté routeur). */
        fun buildMonitorScript(profileName: String, mode: String): String =
            """:local dateint do={:local montharray ( "01","02","03","04","05","06","07","08","09","10","11","12" );:local days [ :pick «d 8 10 ];:local month [ :pick «d 5 7 ];:local year [ :pick «d 0 4 ];:local monthint ([ :find «montharray «month]);:local month («monthint + 1);:if ( [len «month] = 1) do={:local zero ("0");:return [:tonum ("«year«zero«month«days")];} else={:return [:tonum ("«year«month«days")];}}; :local timeint do={ :local hours [ :pick «t 0 2 ]; :local minutes [ :pick «t 3 5 ]; :return («hours * 60 + «minutes) ; }; :local date [ /system clock get date ]; :local time [ /system clock get time ]; :local today [«dateint d=«date] ; :local curtime [«timeint t=«time] ; :foreach i in [ /ip hotspot user find where profile="$profileName" ] do={ :local comment [ /ip hotspot user get «i comment]; :local name [ /ip hotspot user get «i name]; :local gettime [:pic «comment 11 19]; :if ([:pic «comment 4] = "-" and [:pic «comment 7] = "-") do={:local expd [«dateint d=«comment] ; :local expt [«timeint t=«gettime] ; :if ((«expd < «today and «expt < «curtime) or («expd < «today and «expt > «curtime) or («expd = «today and «expt < «curtime)) do={ [ /ip hotspot user $mode «i ]; [ /ip hotspot active remove [find where user=«name] ];}}}""".ros()

        fun factory(session: RouterSessionManager) = viewModelFactory {
            initializer { HotspotProfilesViewModel(session) }
        }
    }
}

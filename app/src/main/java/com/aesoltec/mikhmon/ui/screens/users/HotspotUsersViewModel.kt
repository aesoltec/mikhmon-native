package com.aesoltec.mikhmon.ui.screens.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aesoltec.mikhmon.core.util.RouterOsFormat
import com.aesoltec.mikhmon.domain.RouterSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Formulaire de création/édition d'un utilisateur Hotspot. */
data class UserDraft(
    val id: String? = null,
    val name: String = "",
    val password: String = "",
    val profile: String = "",
    val server: String = "all",
    val timeLimit: String = "",
    val dataLimit: String = "",
    val dataUnit: Long = MB,
    val comment: String = "",
    val disabled: Boolean = false,
    val uptime: String = "",
    val bytesIn: String = "",
    val bytesOut: String = "",
    val mac: String = "",
    val rawComment: String = "",
    val rawDataBytes: Long? = null,
    val originalDataLimit: String = "",
    val originalDataUnit: Long = 1_048_576L,
    val passwordKnown: Boolean = true,
    val passwordChanged: Boolean = false,
) {
    companion object {
        const val MB = 1_048_576L
        const val GB = 1_073_741_824L

        fun fromRow(row: Map<String, String>): UserDraft {
            val bytes = row["limit-bytes-total"]?.toLongOrNull() ?: 0L
            val unit = if (bytes >= GB) GB else MB
            val value = if (bytes > 0) java.math.BigDecimal.valueOf(bytes)
                .divide(java.math.BigDecimal.valueOf(unit)).stripTrailingZeros().toPlainString() else ""
            return UserDraft(
                id = row[".id"], name = row["name"].orEmpty(), password = row["password"].orEmpty(),
                profile = row["profile"].orEmpty(), server = row["server"].orEmpty().ifBlank { "all" },
                timeLimit = row["limit-uptime"].orEmpty(),
                dataLimit = value, rawDataBytes = bytes, originalDataLimit = value, originalDataUnit = unit,
                passwordKnown = row.containsKey("password"),
                dataUnit = unit, comment = row["comment"].orEmpty(), rawComment = row["comment"].orEmpty(),
                disabled = row["disabled"] == "true", uptime = row["uptime"].orEmpty(),
                bytesIn = row["bytes-in"].orEmpty(), bytesOut = row["bytes-out"].orEmpty(),
                mac = row["mac-address"].orEmpty(),
            )
        }
    }
}

/**
 * Liste et actions des utilisateurs Hotspot (hotspot/users.php, adduser.php, userbyname.php
 * et les endpoints du dossier process).
 */
class HotspotUsersViewModel(private val session: RouterSessionManager) : ViewModel() {

    data class UiState(
        val loading: Boolean = false,
        val users: List<Map<String, String>> = emptyList(),
        val profiles: List<String> = emptyList(),
        val servers: List<String> = emptyList(),
        val profileDetails: Map<String, Map<String, String>> = emptyMap(),
        val filterProfile: String = "all",
        val filterComment: String? = null,
        val expiredOnly: Boolean = false,
        val error: String? = null,
        val message: String? = null,
        val draft: UserDraft? = null,
        val saving: Boolean = false,
    ) {
        val comments: List<String>
            get() = users.mapNotNull { it["comment"]?.takeIf { c -> c.isNotBlank() } }.distinct().sorted()
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                // Keep the complete inventory for stable profile and comment selectors.
                val users = session.command("/ip/hotspot/user/print")
                val profileRows = session.command("/ip/hotspot/user/profile/print")
                val profiles = profileRows.mapNotNull { it["name"] }
                val servers = session.command("/ip/hotspot/print").mapNotNull { it["name"] }
                _state.value = _state.value.copy(
                    loading = false, users = users, profiles = profiles, servers = servers,
                    profileDetails = profileRows.mapNotNull { row -> row["name"]?.let { it to row } }.toMap(),
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    fun setProfileFilter(profile: String) {
        _state.value = _state.value.copy(filterProfile = profile)
    }

    fun setCommentFilter(comment: String?) {
        _state.value = _state.value.copy(filterComment = comment)
    }

    fun setExpiredOnly(expired: Boolean) {
        _state.value = _state.value.copy(expiredOnly = expired)
    }

    fun clearFilters() {
        _state.value = _state.value.copy(filterProfile = "all", filterComment = null, expiredOnly = false)
    }

    fun openAdd() {
        _state.value = _state.value.copy(
            draft = UserDraft(profile = _state.value.profiles.firstOrNull().orEmpty()),
            message = null, error = null,
        )
    }

    fun openEdit(row: Map<String, String>) {
        _state.value = _state.value.copy(draft = UserDraft.fromRow(row), message = null, error = null)
    }

    fun closeDraft() {
        _state.value = _state.value.copy(draft = null)
    }

    fun save(draft: UserDraft) {
        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, error = null)
            try {
                val dataBytes = if (draft.id != null && draft.rawDataBytes != null &&
                    draft.dataLimit == draft.originalDataLimit && draft.dataUnit == draft.originalDataUnit) {
                    draft.rawDataBytes
                } else {
                    val amount = draft.dataLimit.ifBlank { "0" }.toBigDecimalOrNull()
                        ?: error("Limite de données invalide")
                    require(amount.signum() >= 0) { "Limite de données invalide" }
                    amount.multiply(java.math.BigDecimal.valueOf(draft.dataUnit)).longValueExact()
                }
                val timeLimit = draft.timeLimit.trim().ifBlank { "0" }
                val comment = buildComment(draft)
                val words = mutableListOf(
                    "=server=${draft.server}", "=name=${RouterOsFormat.sanitizeApiValue(draft.name)}",
                    "=profile=${draft.profile}",
                    "=limit-uptime=$timeLimit", "=limit-bytes-total=$dataBytes", "=comment=${RouterOsFormat.sanitizeApiValue(comment)}",
                )
                if (draft.id == null) {
                    words += "=disabled=no"
                    session.command(listOf("/ip/hotspot/user/add") + words)
                } else {
                    words += "=disabled=${if (draft.disabled) "yes" else "no"}"
                    session.command(listOf("/ip/hotspot/user/set", "=.id=${draft.id}") + words)
                }
                _state.value = _state.value.copy(saving = false, draft = null, message = "Utilisateur enregistré")
                load()
            } catch (e: Exception) {
                _state.value = _state.value.copy(saving = false, error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    private fun buildComment(draft: UserDraft): String {
        val raw = draft.comment.trim()
        if (draft.id != null) {
            if (raw == draft.rawComment) return raw
            if (Regex("^\\d{4}-\\d{2}-\\d{2}(?:[ T]|$)").containsMatchIn(raw)) return raw
            if (raw.startsWith("vc-") || raw.startsWith("up-") || Regex("^[a-z]{3}/\\d{2}/\\d{4}").containsMatchIn(raw)) return raw
        }
        val prefix = if (draft.name == draft.password) "vc-" else "up-"
        return if (raw.startsWith("vc-") || raw.startsWith("up-")) raw else prefix + raw
    }

    fun toggleEnabled(row: Map<String, String>) {
        viewModelScope.launch {
            val id = row[".id"] ?: return@launch
            val enable = row["disabled"] == "true"
            try {
                session.command("/ip/hotspot/user/set", "=.id=$id", "=disabled=${if (enable) "no" else "yes"}")
                load()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    /** Supprime l'utilisateur et ses scripts/schedulers associés, comme process/removehotspotuser.php. */
    fun remove(row: Map<String, String>) {
        viewModelScope.launch {
            try {
                val id = row[".id"] ?: return@launch
                val name = row["name"].orEmpty()
                val scriptIds = session.command("/system/script/print", "?name=$name").mapNotNull { it[".id"] }
                val schedulerIds = session.command("/system/scheduler/print", "?name=$name").mapNotNull { it[".id"] }
                scriptIds.forEach { session.command("/system/script/remove", "=.id=$it") }
                schedulerIds.forEach { session.command("/system/scheduler/remove", "=.id=$it") }
                session.command("/ip/hotspot/user/remove", "=.id=$id")
                _state.value = _state.value.copy(message = "Utilisateur supprimé")
                load()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    /** Réinitialise limites et compteurs puis retire le scheduler, comme process/resethotspotuser.php. */
    fun reset(row: Map<String, String>) {
        viewModelScope.launch {
            try {
                val id = row[".id"] ?: return@launch
                val name = row["name"].orEmpty()
                session.command("/ip/hotspot/user/set", "=.id=$id", "=limit-uptime=0", "=comment=")
                session.command("/ip/hotspot/user/reset-counters", "=.id=$id")
                session.command("/system/scheduler/print", "?name=$name").mapNotNull { it[".id"] }
                    .forEach { session.command("/system/scheduler/remove", "=.id=$it") }
                _state.value = _state.value.copy(message = "Utilisateur réinitialisé")
                load()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    /** Supprime tous les utilisateurs expirés (limit-uptime=1s). */
    fun removeExpired() {
        viewModelScope.launch {
            try {
                val expired = session.command("/ip/hotspot/user/print", "?limit-uptime=1s")
                expired.forEach { user ->
                    user[".id"]?.let { session.command("/ip/hotspot/user/remove", "=.id=$it") }
                }
                _state.value = _state.value.copy(message = "${expired.size} utilisateur(s) expiré(s) supprimé(s)")
                load()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    /** Supprime les utilisateurs inutilisés d'un lot (commentaire), comme removehotspotuserbycomment.php. */
    fun removeByComment(comment: String) {
        viewModelScope.launch {
            try {
                val users = session.command("/ip/hotspot/user/print", "?comment=$comment", "?uptime=00:00:00")
                users.forEach { user -> user[".id"]?.let { session.command("/ip/hotspot/user/remove", "=.id=$it") } }
                _state.value = _state.value.copy(message = "${users.size} utilisateur(s) du lot supprimé(s)")
                load()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    fun clearFeedback() {
        _state.value = _state.value.copy(message = null, error = null)
    }

    companion object {
        fun factory(session: RouterSessionManager) = viewModelFactory {
            initializer { HotspotUsersViewModel(session) }
        }
    }
}

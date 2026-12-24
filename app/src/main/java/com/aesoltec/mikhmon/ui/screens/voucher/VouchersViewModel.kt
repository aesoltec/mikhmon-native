package com.aesoltec.mikhmon.ui.screens.voucher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aesoltec.mikhmon.core.util.RandomCodes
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

data class GenerateParams(
    val qty: Int = 1,
    val server: String = "all",
    val mode: String = "up",
    val length: Int = 4,
    val prefix: String = "",
    val charset: String = "lower",
    val profile: String = "",
    val timeLimit: String = "",
    val dataLimit: String = "",
    val dataUnit: Long = 1_048_576L,
    val comment: String = "",
)

data class GeneratedVoucher(val username: String, val password: String)

/** Génération de vouchers en lot, équivalent de hotspot/generateuser.php. */
class VouchersViewModel(private val session: RouterSessionManager) : ViewModel() {

    data class UiState(
        val loading: Boolean = false,
        val profiles: List<String> = emptyList(),
        val servers: List<String> = emptyList(),
        val totalUsers: Int = 0,
        val userCounts: Map<String, Int> = emptyMap(),
        val generating: Boolean = false,
        val generated: List<GeneratedVoucher> = emptyList(),
        val batchComment: String = "",
        val lastProfile: String = "",
        val profileValidity: String = "",
        val profilePrice: String = "",
        val profileSellingPrice: String = "",
        val lastTimeLimit: String = "",
        val lastDataBytes: Long = 0,
        val statusUser: Map<String, String>? = null,
        val statusProfile: Map<String, String>? = null,
        val statusScheduler: Map<String, String>? = null,
        val statusError: String? = null,
        val error: String? = null,
        val message: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun loadOverview() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                val profiles = session.command("/ip/hotspot/user/profile/print", "=.proplist=name").mapNotNull { it["name"] }
                val users = session.command("/ip/hotspot/user/print", "=.proplist=profile")
                _state.value = _state.value.copy(loading = false, profiles = profiles,
                    totalUsers = users.size, userCounts = users.groupingBy { it["profile"].orEmpty() }.eachCount())
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                val profiles = session.command("/ip/hotspot/user/profile/print").mapNotNull { it["name"] }
                val servers = session.command("/ip/hotspot/print").mapNotNull { it["name"] }
                _state.value = _state.value.copy(loading = false, profiles = profiles, servers = servers)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    fun generate(params: GenerateParams) {
        viewModelScope.launch {
            _state.value = _state.value.copy(generating = true, error = null, message = null)
            try {
                val dataBytes = (params.dataLimit.toLongOrNull() ?: 0L) * params.dataUnit
                val timeLimit = params.timeLimit.trim().ifBlank { "0" }
                val batchComment = "${params.mode}-${Random.nextInt(100, 1000)}-${
                    SimpleDateFormat("MM.dd.yy", Locale.US).format(Date())
                }-${params.comment}"

                val vouchers = mutableListOf<GeneratedVoucher>()
                repeat(params.qty) {
                    val (username, password) = VoucherCodeGenerator.build(params.mode, params.length, params.prefix, params.charset)
                    session.command(
                        "/ip/hotspot/user/add",
                        "=server=${params.server}",
                        "=name=$username",
                        "=password=$password",
                        "=profile=${params.profile}",
                        "=limit-uptime=$timeLimit",
                        "=limit-bytes-total=$dataBytes",
                        "=comment=$batchComment",
                    )
                    vouchers += GeneratedVoucher(username, password)
                }
                val profileRow = session.command("/ip/hotspot/user/profile/print", "?name=${params.profile}").firstOrNull()
                val onLogin = profileRow?.get("on-login").orEmpty().split(",")
                _state.value = _state.value.copy(
                    generating = false, generated = vouchers, batchComment = batchComment,
                    lastProfile = params.profile,
                    profileValidity = onLogin.getOrElse(3) { "" },
                    profilePrice = onLogin.getOrElse(2) { "" },
                    profileSellingPrice = onLogin.getOrElse(4) { "" },
                    lastTimeLimit = timeLimit,
                    lastDataBytes = dataBytes,
                    message = "${vouchers.size} voucher(s) généré(s)",
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(generating = false, error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    /** Vérifie l'état d'un voucher, comme status/index.php et status.php. */
    fun checkUser(name: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(statusError = null, statusUser = null, statusProfile = null, statusScheduler = null)
            try {
                val user = session.command("/ip/hotspot/user/print", "?name=${name.trim()}").firstOrNull()
                if (user == null) {
                    _state.value = _state.value.copy(statusError = "Utilisateur « ${name.trim()} » introuvable")
                    return@launch
                }
                val profile = user["profile"]?.takeIf { it.isNotBlank() }?.let {
                    session.command("/ip/hotspot/user/profile/print", "?name=$it").firstOrNull()
                }
                // Repli du PHP: si le commentaire ne contient pas la date d'expiration,
                // l'échéance est lue sur le scheduler portant le nom de l'utilisateur.
                val comment = user["comment"].orEmpty()
                val hasExpiryComment = Regex("^[a-z]{3}/\\d{2}/\\d{4}", RegexOption.IGNORE_CASE).containsMatchIn(comment)
                val scheduler = if (hasExpiryComment) null else user["name"]?.takeIf { it.isNotBlank() }?.let {
                    session.command("/system/scheduler/print", "?name=$it").firstOrNull()
                }
                _state.value = _state.value.copy(statusUser = user, statusProfile = profile, statusScheduler = scheduler)
            } catch (e: Exception) {
                _state.value = _state.value.copy(statusError = e.message ?: "Erreur RouterOS")
            }
        }
    }

    companion object {
        fun factory(session: RouterSessionManager) = viewModelFactory {
            initializer { VouchersViewModel(session) }
        }
    }
}

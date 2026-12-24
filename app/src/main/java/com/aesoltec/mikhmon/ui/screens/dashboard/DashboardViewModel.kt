package com.aesoltec.mikhmon.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aesoltec.mikhmon.domain.RouterSessionManager
import com.aesoltec.mikhmon.domain.SaleRecord
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Données du tableau de bord RouterOS: ressources, identité, horloge, compteurs et journal. */
class DashboardViewModel(private val session: RouterSessionManager) : ViewModel() {

    data class LiveReport(
        val todayCount: Int = 0,
        val todayIncome: java.math.BigDecimal = java.math.BigDecimal.ZERO,
        val monthCount: Int = 0,
        val monthIncome: java.math.BigDecimal = java.math.BigDecimal.ZERO,
    )

    data class UiState(
        val loading: Boolean = false,
        val resource: Map<String, String> = emptyMap(),
        val identity: String = "",
        val clock: Map<String, String> = emptyMap(),
        val routerboard: Map<String, String> = emptyMap(),
        val hotspotUserCount: Int = 0,
        val activeCount: Int = 0,
        val hotspotServers: List<String> = emptyList(),
        val logs: List<Map<String, String>> = emptyList(),
        val liveReport: LiveReport? = null,
        val error: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()
    private var refreshJob: Job? = null

    fun refresh() {
        viewModelScope.launch { refreshData() }
    }

    /** Rafraîchit le dashboard en boucle, comme l'auto-reload du PHP (`$areload`). */
    fun startAutoRefresh(seconds: Int) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            while (isActive) {
                refreshData()
                delay(seconds.coerceAtLeast(10) * 1_000L)
            }
        }
    }

    fun stopAutoRefresh() {
        refreshJob?.cancel()
        refreshJob = null
    }

    private suspend fun refreshData() {
        if (!_state.value.loading && _state.value.resource.isEmpty()) {
            _state.value = _state.value.copy(loading = true)
        }
        try {
            val resource = session.command("/system/resource/print").firstOrNull().orEmpty()
            val identity = session.command("/system/identity/print").firstOrNull()?.get("name").orEmpty()
            val clock = session.command("/system/clock/print").firstOrNull().orEmpty()
            val routerboard = runCatching { session.command("/system/routerboard/print").firstOrNull().orEmpty() }.getOrDefault(emptyMap())
            val userCount = session.command("/ip/hotspot/user/print", "=count-only=").firstOrNull()?.entries?.firstOrNull()?.value?.toIntOrNull() ?: 0
            val activeCount = session.command("/ip/hotspot/active/print", "=count-only=").firstOrNull()?.entries?.firstOrNull()?.value?.toIntOrNull() ?: 0
            val servers = session.command("/ip/hotspot/print").mapNotNull { it["name"] }
            // Comme dashboard/aload.php : créer la règle de log hotspot si elle manque.
            runCatching {
                val rules = session.command("/system/logging/print", "?prefix=->")
                if (rules.isEmpty()) {
                    session.command(
                        "/system/logging/add",
                        "=action=disk", "=prefix=->", "=topics=hotspot,info,debug",
                    )
                }
            }
            val logs = runCatching {
                session.command("/log/print", "?topics=hotspot,info,debug").reversed().take(20)
            }.getOrDefault(emptyList())
            // Rapport live (report/livereport.php) : ventes du jour et du mois depuis les scripts Mikhmon.
            val liveReport = runCatching {
                val monthKey = SimpleDateFormat("MMyyyy", Locale.US).format(Date())
                val records = session.command("/system/script/print", "?owner=$monthKey").mapNotNull { SaleRecord.fromRow(it) }
                // Mikhmon compare le champ date du nom de script à Y-m-d calculé
                // dans le fuseau configuré du profil, pas au format brut RouterOS.
                val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val todayRecords = if (todayKey.isBlank()) emptyList() else records.filter { it.date == todayKey }
                LiveReport(
                    todayCount = todayRecords.size,
                    todayIncome = todayRecords.sumOf { it.price },
                    monthCount = records.size,
                    monthIncome = records.sumOf { it.price },
                )
            }.getOrNull()
            _state.value = UiState(
                resource = resource, identity = identity, clock = clock, routerboard = routerboard,
                hotspotUserCount = userCount, activeCount = activeCount, hotspotServers = servers,
                logs = logs, liveReport = liveReport,
            )
        } catch (e: Exception) {
            _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur RouterOS")
        }
    }

    companion object {
        fun factory(session: RouterSessionManager) = viewModelFactory {
            initializer { DashboardViewModel(session) }
        }
    }
}

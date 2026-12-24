package com.aesoltec.mikhmon.ui.screens.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aesoltec.mikhmon.domain.RouterSessionManager
import com.aesoltec.mikhmon.domain.SaleRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Rapport des ventes stocké par Mikhmon dans les scripts RouterOS
 * (system/script, commentaire "mikhmon"), comme report/selling.php.
 */
class ReportsViewModel(private val session: RouterSessionManager) : ViewModel() {

    enum class PeriodFilter { ALL, DAY, MONTH }

    data class UiState(
        val loading: Boolean = false,
        val records: List<SaleRecord> = emptyList(),
        val period: PeriodFilter = PeriodFilter.ALL,
        val day: String = "",
        val month: String = "",
        val prefix: String = "",
        val error: String? = null,
        val message: String? = null,
    ) {
        val filtered: List<SaleRecord>
            get() = if (prefix.isBlank()) records else records.filter { record ->
                listOf(record.user, record.profile, record.comment, record.date, record.time)
                    .any { it.contains(prefix.trim(), ignoreCase = true) }
            }
        val total: java.math.BigDecimal get() = filtered.sumOf { it.price }
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun load(period: PeriodFilter = _state.value.period, day: String = _state.value.day, month: String = _state.value.month) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, message = null, period = period, day = day, month = month)
            try {
                val query = when (period) {
                    PeriodFilter.DAY -> listOf("?source=$day")
                    PeriodFilter.MONTH -> listOf("?owner=$month")
                    PeriodFilter.ALL -> listOf("?comment=mikhmon")
                }
                val rows = session.command(listOf("/system/script/print") + query)
                val records = rows.mapNotNull { SaleRecord.fromRow(it) }
                _state.value = _state.value.copy(loading = false, records = records)
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    fun setPrefix(prefix: String) {
        _state.value = _state.value.copy(prefix = prefix)
    }

    fun deletePeriod() {
        viewModelScope.launch {
            val current = _state.value
            _state.value = current.copy(loading = true, error = null, message = null)
            try {
                val query = when (current.period) {
                    PeriodFilter.DAY -> listOf("?source=${current.day}")
                    PeriodFilter.MONTH -> listOf("?owner=${current.month}")
                    PeriodFilter.ALL -> listOf("?comment=mikhmon")
                }
                val ids = session.command(listOf("/system/script/print") + query + "=.proplist=.id").mapNotNull { it[".id"] }
                ids.forEach { session.command("/system/script/remove", "=.id=$it") }
                val rows = session.command(listOf("/system/script/print") + query)
                _state.value = _state.value.copy(
                    loading = false, records = rows.mapNotNull { SaleRecord.fromRow(it) },
                    message = "${ids.size} enregistrement(s) supprimé(s)",
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    companion object {
        fun factory(session: RouterSessionManager) = viewModelFactory {
            initializer { ReportsViewModel(session) }
        }
    }
}

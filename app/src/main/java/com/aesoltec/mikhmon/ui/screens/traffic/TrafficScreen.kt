package com.aesoltec.mikhmon.ui.screens.traffic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aesoltec.mikhmon.domain.RouterSessionManager
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.components.ErrorBox
import com.aesoltec.mikhmon.ui.components.MikhmonScreen
import com.aesoltec.mikhmon.ui.components.SimpleDropdown
import com.aesoltec.mikhmon.ui.components.VerticalSpacer
import com.aesoltec.mikhmon.ui.i18n.t
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Monitor du trafic d'une interface, équivalent de traffic/trafficmonitor.php. */
class TrafficViewModel(private val session: RouterSessionManager) : ViewModel() {

    data class UiState(
        val interfaces: List<String> = emptyList(),
        val selected: String? = null,
        val txBps: Long = 0,
        val rxBps: Long = 0,
        val error: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()
    private var polling: Job? = null

    fun loadInterfaces() {
        viewModelScope.launch {
            try {
                val interfaces = session.command("/interface/print").mapNotNull { it["name"] }
                _state.value = _state.value.copy(interfaces = interfaces)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    fun select(interfaceName: String) {
        polling?.cancel()
        _state.value = _state.value.copy(selected = interfaceName, error = null)
        polling = viewModelScope.launch {
            while (isActive) {
                try {
                    val row = session.command("/interface/monitor-traffic", "=interface=$interfaceName", "=once=").firstOrNull()
                    _state.value = _state.value.copy(
                        txBps = row?.get("tx-bits-per-second")?.toLongOrNull() ?: 0,
                        rxBps = row?.get("rx-bits-per-second")?.toLongOrNull() ?: 0,
                        error = null,
                    )
                } catch (e: Exception) {
                    _state.value = _state.value.copy(error = e.message ?: "Erreur RouterOS")
                }
                delay(3_000)
            }
        }
    }

    override fun onCleared() {
        polling?.cancel()
        super.onCleared()
    }

    companion object {
        fun factory(session: RouterSessionManager) = viewModelFactory {
            initializer { TrafficViewModel(session) }
        }
    }
}

@Composable
fun TrafficScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    val traffic: TrafficViewModel = viewModel(factory = TrafficViewModel.factory(vm.session))
    val state by traffic.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { traffic.loadInterfaces() }

    MikhmonScreen(title = t("_traffic_monitor", "Monitor trafic"), onOpenDrawer = onOpenDrawer) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SimpleDropdown(
                label = t("_select_interface", "Sélectionner une interface"),
                value = state.selected ?: t("_select_interface", "Sélectionner une interface"),
                options = state.interfaces,
                onSelect = { traffic.select(it) },
                modifier = Modifier.fillMaxWidth(),
            )
            state.error?.let { ErrorBox(it) }
            if (state.selected == null) {
                Text(
                    t("_loading_interface", "Choisissez une interface pour suivre son trafic en direct (rafraîchi toutes les 3 s)."),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                VerticalSpacer(4)
                TrafficCard(label = "Tx", bitsPerSecond = state.txBps, max = maxOf(state.txBps, state.rxBps, 1), color = MaterialTheme.colorScheme.primary)
                TrafficCard(label = "Rx", bitsPerSecond = state.rxBps, max = maxOf(state.txBps, state.rxBps, 1), color = MaterialTheme.colorScheme.tertiary)
                Text(
                    t("_traffic_interface", "Interface") + " : ${state.selected}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

@Composable
private fun TrafficCard(label: String, bitsPerSecond: Long, max: Long, color: androidx.compose.ui.graphics.Color) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                Text(formatBits(bitsPerSecond), style = MaterialTheme.typography.titleMedium, color = color)
            }
            Box(
                Modifier.fillMaxWidth().height(10.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(5.dp)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth((bitsPerSecond.toFloat() / max.toFloat()).coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(color, RoundedCornerShape(5.dp)),
                )
            }
        }
    }
}

private fun formatBits(bits: Long): String = when {
    bits >= 1_000_000_000 -> String.format(java.util.Locale.US, "%.2f Gbps", bits / 1_000_000_000.0)
    bits >= 1_000_000 -> String.format(java.util.Locale.US, "%.2f Mbps", bits / 1_000_000.0)
    bits >= 1_000 -> String.format(java.util.Locale.US, "%.1f kbps", bits / 1_000.0)
    else -> "$bits bps"
}

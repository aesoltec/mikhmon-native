package com.aesoltec.mikhmon.ui.screens.traffic

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
        val samples: List<Pair<Long, Long>> = emptyList(),
        val error: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()
    private var polling: Job? = null

    fun loadInterfaces(preferred: String? = null) {
        viewModelScope.launch {
            try {
                val interfaces = session.command("/interface/print").mapNotNull { it["name"] }
                _state.value = _state.value.copy(interfaces = interfaces)
                if (_state.value.selected == null && interfaces.isNotEmpty()) {
                    select(preferred?.takeIf { it in interfaces } ?: interfaces.first())
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: "Erreur RouterOS")
            }
        }
    }

    fun select(interfaceName: String) {
        polling?.cancel()
        _state.value = _state.value.copy(selected = interfaceName, error = null, samples = emptyList())
        polling = viewModelScope.launch {
            while (isActive) {
                try {
                    val row = session.command("/interface/monitor-traffic", "=interface=$interfaceName", "=once=").firstOrNull()
                    val tx = row?.get("tx-bits-per-second")?.toLongOrNull() ?: 0
                    val rx = row?.get("rx-bits-per-second")?.toLongOrNull() ?: 0
                    _state.value = _state.value.copy(
                        txBps = tx, rxBps = rx,
                        samples = (_state.value.samples + (tx to rx)).takeLast(20),
                        error = null,
                    )
                } catch (e: Exception) {
                    _state.value = _state.value.copy(error = e.message ?: "Erreur RouterOS")
                }
                delay(3_000)
            }
        }
    }

    fun stop() {
        polling?.cancel()
        _state.value = _state.value.copy(selected = null)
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

/** Graphique des vingt dernières mesures Tx et Rx, comme le moniteur PHP. */
@Composable
fun TrafficChart(state: TrafficViewModel.UiState) {
    val txColor = Color(0xFF20A8D8)
    val rxColor = Color(0xFFF86C6B)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Interface ${state.selected.orEmpty()}", style = MaterialTheme.typography.titleSmall)
        Canvas(Modifier.fillMaxWidth().height(170.dp)) {
            for (i in 0..4) {
                val y = size.height * i / 4
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
            }
            val maximum = state.samples.maxOfOrNull { maxOf(it.first, it.second) }?.coerceAtLeast(1) ?: 1
            for ((color, tx) in listOf(txColor to true, rxColor to false)) {
                state.samples.zipWithNext().forEachIndexed { index, (a, b) ->
                    fun point(value: Pair<Long, Long>, x: Int): Offset {
                        val rate = if (tx) value.first else value.second
                        return Offset(size.width * x / 19, size.height * (1f - rate.toFloat() / maximum))
                    }
                    drawLine(color, point(a, index), point(b, index + 1), 3f)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("● Tx ${formatBits(state.txBps)}", color = txColor, style = MaterialTheme.typography.bodySmall)
            Text("● Rx ${formatBits(state.rxBps)}", color = rxColor, style = MaterialTheme.typography.bodySmall)
        }
        state.error?.let { ErrorBox(it) }
    }
}

@Composable
fun TrafficScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    val traffic: TrafficViewModel = viewModel(factory = TrafficViewModel.factory(vm.session))
    val state by traffic.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { traffic.loadInterfaces(vm.activeProfile?.interfaceName) }
    DisposableEffect(Unit) { onDispose { traffic.stop() } }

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
                TrafficChart(state)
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

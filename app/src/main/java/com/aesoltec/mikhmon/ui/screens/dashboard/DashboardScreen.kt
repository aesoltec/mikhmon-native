package com.aesoltec.mikhmon.ui.screens.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aesoltec.mikhmon.core.util.RouterOsFormat
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.components.ConfirmDialog
import com.aesoltec.mikhmon.ui.components.ErrorBox
import com.aesoltec.mikhmon.ui.components.KeyValueRow
import com.aesoltec.mikhmon.ui.components.LoadingBox
import com.aesoltec.mikhmon.ui.components.MikhmonScreen
import com.aesoltec.mikhmon.ui.i18n.t
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    val dash: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(vm.session))
    val state by dash.state.collectAsStateWithLifecycle()
    DisposableEffect(Unit) {
        dash.startAutoRefresh(vm.activeProfile?.reloadSeconds ?: 10)
        onDispose { dash.stopAutoRefresh() }
    }
    val scope = rememberCoroutineScope()
    var powerAction by remember { mutableStateOf<String?>(null) }
    var powerError by remember { mutableStateOf<String?>(null) }

    MikhmonScreen(
        title = t("_dashboard", "Tableau de bord"),
        onOpenDrawer = onOpenDrawer,
        actions = {
            IconButton(onClick = { dash.refresh() }) { Icon(Icons.Outlined.Refresh, "Actualiser") }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            state.error?.let { ErrorBox(it) { dash.refresh() } }
            if (state.loading && state.resource.isEmpty()) LoadingBox()
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(state.identity.ifBlank { "MikroTik" }, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        state.routerboard["model"].orEmpty().ifBlank { state.resource["board-name"].orEmpty() },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text("RouterOS ${state.resource["version"].orEmpty()}", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (state.resource.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(t("_resource", "Ressources"), style = MaterialTheme.typography.titleMedium)
                        KeyValueRow(t("_uptime", "Uptime"), RouterOsFormat.humanDuration(state.resource["uptime"]))
                        KeyValueRow(t("_cpu_load", "Charge CPU"), "${state.resource["cpu-load"].orEmpty()} %")
                        KeyValueRow(t("_free_memory", "Mémoire libre"), RouterOsFormat.formatBytes(state.resource["free-memory"]))
                        KeyValueRow(t("_free_hdd", "Disque libre"), RouterOsFormat.formatBytes(state.resource["free-hdd-space"]))
                        KeyValueRow(t("_architecture", "Architecture"), state.resource["architecture-name"].orEmpty())
                        KeyValueRow(t("_board_name", "Nom de la carte"), state.resource["board-name"].orEmpty())
                    }
                }
            }
            if (state.clock.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(t("_system_time", "Heure du routeur"), style = MaterialTheme.typography.titleMedium)
                        KeyValueRow(t("_date", "Date"), state.clock["date"].orEmpty())
                        KeyValueRow(t("_time", "Heure"), state.clock["time"].orEmpty())
                        KeyValueRow(t("_timezone", "Fuseau"), state.clock["time-zone-name"].orEmpty())
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("${state.hotspotUserCount}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        Text(t("_users", "Utilisateurs"), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("${state.activeCount}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        Text(t("_hotspot_active", "Actifs"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            val live = state.liveReport
            if (live != null && vm.activeProfile?.liveReportEnabled == true) {
                val currency = vm.activeProfile?.currency.orEmpty()
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(t("_live_report", "Rapport live"), style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${t("_today", "Aujourd'hui")} : ${live.todayCount} voucher(s) · $currency ${live.todayIncome}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            "${t("_this_month", "Ce mois")} : ${live.monthCount} voucher(s) · $currency ${live.monthIncome}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            if (state.hotspotServers.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Hotspot", style = MaterialTheme.typography.titleMedium)
                        state.hotspotServers.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            if (state.logs.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(t("_hotspot_log", "Journal hotspot"), style = MaterialTheme.typography.titleMedium)
                        state.logs.forEach { entry ->
                            Text(
                                listOfNotNull(entry["time"], entry["message"]).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
            powerError?.let { ErrorBox(it) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { powerAction = "/system/reboot" }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.PowerSettingsNew, null, Modifier.size(18.dp))
                    Text(" ${t("_reboot", "Redémarrer")}")
                }
                OutlinedButton(onClick = { powerAction = "/system/shutdown" }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.PowerSettingsNew, null, Modifier.size(18.dp))
                    Text(" ${t("_shutdown", "Éteindre")}")
                }
            }
        }
    }
    powerAction?.let { action ->
        ConfirmDialog(
            title = if (action.endsWith("reboot")) t("_reboot", "Redémarrer le routeur ?") else t("_shutdown", "Éteindre le routeur ?"),
            message = t("_power_warning", "Le routeur sera indisponible et la session sera fermée."),
            confirmLabel = t("_confirm", "Confirmer"),
            destructive = true,
            onConfirm = {
                val command = action
                powerAction = null
                scope.launch {
                    try {
                        vm.session.command(listOf(command))
                    } catch (e: Exception) {
                        powerError = e.message
                    } finally {
                        vm.disconnect()
                    }
                }
            },
            onDismiss = { powerAction = null },
        )
    }
}

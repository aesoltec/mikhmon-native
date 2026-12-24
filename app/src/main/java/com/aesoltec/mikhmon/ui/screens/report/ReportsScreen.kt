package com.aesoltec.mikhmon.ui.screens.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Money
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aesoltec.mikhmon.core.print.PrintTable
import com.aesoltec.mikhmon.core.print.printTable
import com.aesoltec.mikhmon.domain.SaleRecord
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.components.ConfirmDialog
import com.aesoltec.mikhmon.ui.components.EmptyBox
import com.aesoltec.mikhmon.ui.components.ErrorBox
import com.aesoltec.mikhmon.ui.components.LoadingBox
import com.aesoltec.mikhmon.ui.components.MikhmonScreen
import com.aesoltec.mikhmon.ui.i18n.t
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ReportTab { SALES, USER_LOG, SUMMARY }

/** Rapports: ventes, journal utilisateur et résumé par jour, avec impression PDF. */
@Composable
fun ReportsScreen(vm: AppViewModel, onOpenDrawer: () -> Unit, userLog: Boolean = false) {
    val reportsVm: ReportsViewModel = viewModel(factory = ReportsViewModel.factory(vm.session))
    val state by reportsVm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { reportsVm.load() }

    val context = LocalContext.current
    val currency = vm.activeProfile?.currency.orEmpty()
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val thisMonth = remember { SimpleDateFormat("MMyyyy", Locale.US).format(Date()) }
    var day by remember { mutableStateOf(today) }
    var month by remember { mutableStateOf(thisMonth) }
    var tab by remember { mutableStateOf(if (userLog) ReportTab.USER_LOG else ReportTab.SALES) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun printCurrent() {
        val table = when (tab) {
            ReportTab.SALES -> PrintTable(
                title = "Rapport de ventes",
                subtitle = "$currency · ${state.period} ${state.day}${state.month}",
                columns = listOf("Date", "Heure", "Utilisateur", "Profil", "Commentaire", "Prix"),
                columnWidths = listOf(1f, 1f, 1.6f, 1.2f, 2f, 0.9f),
                rows = state.filtered.map {
                    listOf(it.date, it.time, it.user, it.profile, it.comment, "$currency ${it.price}")
                },
                footer = "Total : $currency ${state.total} · ${state.filtered.size} voucher(s)",
            )
            ReportTab.USER_LOG -> PrintTable(
                title = "Journal utilisateur",
                subtitle = "$currency · ${state.period} ${state.day}${state.month}",
                columns = listOf("Date", "Heure", "Utilisateur", "Adresse", "MAC", "Validité"),
                columnWidths = listOf(1f, 1f, 1.5f, 1.3f, 1.6f, 1f),
                rows = state.filtered.map {
                    listOf(it.date, it.time, it.user, it.address, it.mac, it.validity)
                },
                footer = "${state.filtered.size} connexion(s)",
            )
            ReportTab.SUMMARY -> {
                val byDay = state.filtered.groupBy { it.date }.toSortedMap()
                PrintTable(
                    title = "Résumé des ventes",
                    subtitle = "$currency · $month",
                    columns = listOf("Date", "Vouchers", "Montant"),
                    columnWidths = listOf(2f, 1f, 1.5f),
                    rows = byDay.map { (date, records) ->
                        listOf(date, "${records.size}", "$currency ${records.sumOf { it.price }}")
                    },
                    footer = "Total : $currency ${state.total} · ${state.filtered.size} voucher(s)",
                )
            }
        }
        printTable(context, table)
    }

    MikhmonScreen(
        title = t("_report", "Rapports"),
        onOpenDrawer = onOpenDrawer,
        actions = {
            IconButton(onClick = { printCurrent() }) { Icon(Icons.Outlined.Print, "Imprimer") }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = tab == ReportTab.SALES, onClick = { tab = ReportTab.SALES }, label = { Text(t("_selling_report", "Ventes")) })
                FilterChip(selected = tab == ReportTab.USER_LOG, onClick = { tab = ReportTab.USER_LOG }, label = { Text(t("_user_log", "Journal")) })
                FilterChip(selected = tab == ReportTab.SUMMARY, onClick = { tab = ReportTab.SUMMARY }, label = { Text(t("_resume", "Résumé")) })
                OutlinedButton(onClick = { reportsVm.load(ReportsViewModel.PeriodFilter.ALL) }) { Text(t("_all", "Tout")) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    day, { day = it }, label = { Text(t("_date", "Date")) },
                    singleLine = true, modifier = Modifier.weight(1f).padding(top = 4.dp),
                )
                OutlinedTextField(
                    month, { month = it }, label = { Text("Mois (MMyyyy)") },
                    singleLine = true, modifier = Modifier.weight(1f).padding(top = 4.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { reportsVm.load(ReportsViewModel.PeriodFilter.DAY, day = day) }) { Text(t("_filter", "Filtrer")) }
                OutlinedButton(onClick = { reportsVm.load(ReportsViewModel.PeriodFilter.MONTH, month = month) }) { Text("Mois") }
                OutlinedButton(onClick = { confirmDelete = true }, enabled = state.records.isNotEmpty()) {
                    Icon(Icons.Outlined.Delete, null, Modifier.padding(end = 4.dp))
                    Text(t("_delete_data", "Supprimer"))
                }
            }
            OutlinedTextField(
                state.prefix,
                { reportsVm.setPrefix(it) },
                label = { Text(t("_prefix", "Préfixe utilisateur")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            )
            state.error?.let { ErrorBox(it) { reportsVm.load() } }
            state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
            if (state.loading) LoadingBox()
            else if (tab == ReportTab.SUMMARY) SummaryContent(state.filtered, currency)
            else RecordsContent(state.filtered, userLog = tab == ReportTab.USER_LOG)
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = t("_delete_data", "Supprimer les données"),
            message = when (state.period) {
                ReportsViewModel.PeriodFilter.DAY -> "Toutes les ventes du ${state.day}."
                ReportsViewModel.PeriodFilter.MONTH -> "Toutes les ventes du mois ${state.month}."
                ReportsViewModel.PeriodFilter.ALL -> "Toutes les ventes Mikhmon."
            },
            confirmLabel = t("_delete", "Supprimer"),
            destructive = true,
            onConfirm = { reportsVm.deletePeriod(); confirmDelete = false },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun RecordsContent(records: List<SaleRecord>, userLog: Boolean) {
    if (records.isEmpty()) {
        EmptyBox(t("_no_data", "Aucune donnée"), Icons.Outlined.Money)
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
        items(records, key = { it.id }) { record ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(record.user.ifBlank { "-" }, style = MaterialTheme.typography.titleSmall)
                        Text("${record.price}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        "${record.date} ${record.time} · ${record.profile}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                    if (userLog) {
                        Text("${record.address} · ${record.mac} · ${record.validity}", style = MaterialTheme.typography.bodySmall)
                    } else if (record.comment.isNotBlank()) {
                        Text(record.comment, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

/** Résumé des ventes par jour avec barres proportionnelles (équivalent du graphique PHP). */
@Composable
private fun SummaryContent(records: List<SaleRecord>, currency: String) {
    if (records.isEmpty()) {
        EmptyBox(t("_no_data", "Aucune donnée"), Icons.Outlined.Money)
        return
    }
    val byDay = records.groupBy { it.date }.toSortedMap()
    val max = byDay.values.maxOf { recordsOfDay -> recordsOfDay.sumOf { it.price } }.coerceAtLeast(java.math.BigDecimal.ONE)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${records.size} ${t("_items", "élément(s)")}", style = MaterialTheme.typography.bodyMedium)
                    Text("$currency ${records.sumOf { it.price }}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        items(byDay.entries.toList(), key = { it.key }) { (date, recordsOfDay) ->
            val total = recordsOfDay.sumOf { it.price }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(date, style = MaterialTheme.typography.bodyMedium)
                        Text("${recordsOfDay.size} · $currency $total", style = MaterialTheme.typography.bodySmall)
                    }
                    Box(
                        Modifier.fillMaxWidth().height(8.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp)),
                    ) {
                        Box(
                            Modifier.fillMaxWidth(total.toFloat() / max.toFloat())
                                .height(8.dp)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)),
                        )
                    }
                }
            }
        }
    }
}

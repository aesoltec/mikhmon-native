package com.aesoltec.mikhmon.ui.screens.quickprint

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aesoltec.mikhmon.core.print.printVouchers
import com.aesoltec.mikhmon.core.util.RouterOsFormat
import com.aesoltec.mikhmon.data.model.VoucherData
import com.aesoltec.mikhmon.data.model.VoucherTemplateKind
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.components.ConfirmDialog
import com.aesoltec.mikhmon.ui.components.EmptyBox
import com.aesoltec.mikhmon.ui.components.ErrorBox
import com.aesoltec.mikhmon.ui.components.LoadingBox
import com.aesoltec.mikhmon.ui.components.MikhmonScreen
import com.aesoltec.mikhmon.ui.components.SimpleDropdown
import com.aesoltec.mikhmon.ui.i18n.t

/** Quick Print: packages sauvegardés sur le routeur et génération/impression en un clic. */
@Composable
fun QuickPrintScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    val quickVm: QuickPrintViewModel = viewModel(factory = QuickPrintViewModel.factory(vm.session))
    val state by quickVm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { quickVm.load() }
    val context = LocalContext.current
    val routerLogo = remember(vm.activeProfile?.id) { vm.activeProfile?.id?.let { vm.logos.load(it) } }

    val draft = state.draft
    if (draft != null) {
        QuickPrintForm(vm, state, draft, quickVm)
        return
    }

    var deleteTarget by remember { mutableStateOf<QuickPrintPackage?>(null) }

    MikhmonScreen(
        title = t("_quick_print", "Quick Print"),
        onOpenDrawer = onOpenDrawer,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { quickVm.openAdd() },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text("Nouveau package") },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 12.dp)) {
            state.error?.let { ErrorBox(it) { quickVm.load() } }
            state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
            state.generated?.let { generated ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Voucher généré", style = MaterialTheme.typography.titleSmall)
                        Text("${generated.username}  ·  ${generated.password}", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                val profile = vm.activeProfile
                                val pkg = generated.packageRef
                                val price = pkg.sellingPrice.takeIf { it.isNotBlank() && it != "0" } ?: pkg.price
                                val voucher = VoucherData(
                                    hotspotName = profile?.hotspotName.orEmpty(),
                                    username = generated.username, password = generated.password,
                                    profile = pkg.profile, timeLimit = pkg.timeLimit,
                                    dataLimit = if (pkg.dataLimitBytes > 0) RouterOsFormat.formatBytes(pkg.dataLimitBytes) else "",
                                    price = if (price.isNotBlank()) "${profile?.currency.orEmpty()} $price" else "",
                                    validity = pkg.validity, comment = pkg.comment,
                                    dnsName = profile?.dnsName.orEmpty(), number = 1, qrRequested = true,
                                )
                                printVouchers(
                                    context, listOf(voucher), VoucherTemplateKind.THERMAL,
                                    vm.voucherTemplates.load(VoucherTemplateKind.THERMAL), routerLogo,
                                )
                            }) {
                                Icon(Icons.Outlined.Print, null, Modifier.size(18.dp))
                                Text(" Imprimer")
                            }
                            OutlinedButton(onClick = { quickVm.clearGenerated() }) { Text(t("_close", "Fermer")) }
                        }
                    }
                }
            }
            if (state.loading && state.packages.isEmpty()) LoadingBox()
            else if (state.packages.isEmpty()) EmptyBox("Aucun package Quick Print sur ce routeur.")
            else LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
                items(state.packages, key = { it.id }) { packageRow ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(packageRow.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${packageRow.profile} · ${packageRow.mode} · ${packageRow.length} car. · srv ${packageRow.server}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline,
                                    )
                                }
                                IconButton(onClick = { quickVm.openEdit(packageRow) }) { Icon(Icons.Outlined.Edit, "Modifier") }
                                IconButton(onClick = { deleteTarget = packageRow }) {
                                    Icon(Icons.Outlined.Delete, "Supprimer", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Text(
                                listOfNotNull(
                                    packageRow.validity.takeIf { it.isNotBlank() }?.let { "Validité: $it" },
                                    packageRow.timeLimit.takeIf { it.isNotBlank() }?.let { "Temps: $it" },
                                    packageRow.dataLimitBytes.takeIf { it > 0 }?.let { "Données: ${RouterOsFormat.formatBytes(it)}" },
                                    packageRow.price.takeIf { it.isNotBlank() && it != "0" }?.let { "Prix: $it" },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Button(onClick = { quickVm.generateOne(packageRow) }, enabled = packageRow.profile.isNotBlank()) {
                                Text("Générer un voucher")
                            }
                        }
                    }
                }
            }
        }
    }
    deleteTarget?.let { target ->
        ConfirmDialog(
            title = "Supprimer ce package ?",
            message = target.name,
            confirmLabel = t("_delete", "Supprimer"),
            destructive = true,
            onConfirm = { quickVm.delete(target); deleteTarget = null },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun QuickPrintForm(
    vm: AppViewModel,
    state: QuickPrintViewModel.UiState,
    draft: QuickPrintPackage,
    quickVm: QuickPrintViewModel,
) {
    var name by remember(draft) { mutableStateOf(draft.name) }
    var server by remember(draft) { mutableStateOf(draft.server) }
    var mode by remember(draft) { mutableStateOf(draft.mode) }
    var length by remember(draft) { mutableStateOf(draft.length.toString()) }
    var prefix by remember(draft) { mutableStateOf(draft.prefix) }
    var charset by remember(draft) { mutableStateOf(draft.charset) }
    var profile by remember(draft) { mutableStateOf(draft.profile) }
    var timeLimit by remember(draft) { mutableStateOf(draft.timeLimit) }
    var dataLimit by remember(draft) { mutableStateOf(if (draft.dataLimitBytes > 0) (draft.dataLimitBytes / 1_048_576).toString() else "") }
    var comment by remember(draft) { mutableStateOf(draft.comment) }

    val charsets = listOf(
        "lower" to "abcd", "upper" to "ABCD", "upplow" to "aBcD",
        "mix" to "5ab2c34d", "mix1" to "5AB2C34D", "mix2" to "5aB2c34D", "num" to "1234",
    )
    LaunchedEffect(state.profiles) { if (profile.isBlank()) profile = state.profiles.firstOrNull().orEmpty() }

    MikhmonScreen(title = if (draft.id.isNullOrBlank()) "Nouveau package" else "Modifier ${draft.name}", onOpenDrawer = { quickVm.closeDraft() }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(name, { name = it }, label = { Text(t("_name", "Nom")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            SimpleDropdown("Server", server, listOf("all") + state.servers, { server = it }, Modifier.fillMaxWidth())
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = mode == "up", onClick = { mode = "up" }, label = { Text(t("_user_pass", "User ≠ Pass")) })
                FilterChip(selected = mode == "vc", onClick = { mode = "vc" }, label = { Text(t("_user_user", "User = User")) })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SimpleDropdown(t("_user_length", "Longueur"), length, listOf("3", "4", "5", "6", "7", "8"), { length = it }, Modifier.weight(1f))
                OutlinedTextField(prefix, { prefix = it.take(6) }, label = { Text(t("_prefix", "Préfixe")) }, singleLine = true, modifier = Modifier.weight(1f))
            }
            SimpleDropdown(
                t("_character", "Caractères"), charsets.firstOrNull { it.first == charset }?.second ?: "abcd",
                charsets.map { it.second }, { label -> charsets.firstOrNull { it.second == label }?.let { charset = it.first } },
                Modifier.fillMaxWidth(),
            )
            SimpleDropdown(t("_profile", "Profil"), profile, state.profiles, { profile = it }, Modifier.fillMaxWidth())
            OutlinedTextField(
                timeLimit, { timeLimit = it }, label = { Text(t("_time_limit", "Limite de temps")) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                dataLimit, { dataLimit = it.filter(Char::isDigit) },
                label = { Text(t("_data_limit", "Limite de données (MB)")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(comment, { comment = it }, label = { Text(t("_comment", "Commentaire")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            state.error?.let { ErrorBox(it) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !state.saving && name.isNotBlank() && profile.isNotBlank(),
                    onClick = {
                        quickVm.save(
                            draft.copy(
                                name = name, server = server, mode = mode, length = length.toIntOrNull() ?: 4,
                                prefix = prefix, charset = charset, profile = profile, timeLimit = timeLimit,
                                dataLimitBytes = (dataLimit.toLongOrNull() ?: 0) * 1_048_576, comment = comment,
                            )
                        )
                    },
                ) { Text(if (state.saving) "…" else t("_save", "Enregistrer")) }
                OutlinedButton(onClick = { quickVm.closeDraft() }) { Text(t("_cancel", "Annuler")) }
            }
        }
    }
}

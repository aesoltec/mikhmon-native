package com.aesoltec.mikhmon.ui.screens.voucher

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.aesoltec.mikhmon.ui.components.EmptyBox
import com.aesoltec.mikhmon.ui.components.ErrorBox
import com.aesoltec.mikhmon.ui.components.KeyValueRow
import com.aesoltec.mikhmon.ui.components.MikhmonScreen
import com.aesoltec.mikhmon.ui.components.SectionCard
import com.aesoltec.mikhmon.ui.components.SimpleDropdown
import com.aesoltec.mikhmon.ui.i18n.t

/** Construit les données d'impression à partir du dernier lot généré. */
private fun buildVoucherData(vm: AppViewModel, state: VouchersViewModel.UiState, qr: Boolean): List<VoucherData> {
    val profile = vm.activeProfile
    val priceValue = state.profileSellingPrice.takeIf { it.isNotBlank() && it != "0" } ?: state.profilePrice
    return state.generated.mapIndexed { index, voucher ->
        VoucherData(
            hotspotName = profile?.hotspotName.orEmpty(),
            username = voucher.username,
            password = voucher.password,
            profile = state.lastProfile,
            timeLimit = state.lastTimeLimit,
            dataLimit = if (state.lastDataBytes > 0) RouterOsFormat.formatBytes(state.lastDataBytes) else "",
            price = if (priceValue.isNotBlank()) "${profile?.currency.orEmpty()} $priceValue" else "",
            validity = state.profileValidity,
            comment = state.batchComment,
            dnsName = profile?.dnsName.orEmpty(),
            number = index + 1,
            qrRequested = qr,
        )
    }
}

/** Génération de vouchers en lot avec aperçu des codes créés. */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun VouchersScreen(vm: AppViewModel, onOpenDrawer: () -> Unit, initialProfile: String = "",
    onClose: () -> Unit = {}, onUsers: () -> Unit = {}) {
    val voucherVm: VouchersViewModel = viewModel(factory = VouchersViewModel.factory(vm.session))
    val state by voucherVm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { voucherVm.load() }

    var qty by remember { mutableStateOf("1") }
    var server by remember { mutableStateOf("all") }
    var mode by remember { mutableStateOf("up") }
    var length by remember { mutableStateOf("4") }
    var prefix by remember { mutableStateOf("") }
    var charset by remember { mutableStateOf("lower") }
    var profile by remember { mutableStateOf(initialProfile) }
    var timeLimit by remember { mutableStateOf("") }
    var dataLimit by remember { mutableStateOf("") }
    var dataUnit by remember { mutableStateOf(1_048_576L) }
    var comment by remember { mutableStateOf("") }
    var qr by remember { mutableStateOf(false) }
    var statusQuery by remember { mutableStateOf("") }
    val context = LocalContext.current
    val routerLogo = remember(vm.activeProfile?.id) {
        vm.activeProfile?.id?.let { vm.logos.load(it) }
    }

    val charsets = listOf(
        "lower" to "abcd", "upper" to "ABCD", "upplow" to "aBcD",
        "mix" to "5ab2c34d", "mix1" to "5AB2C34D", "mix2" to "5aB2c34D", "num" to "1234",
    )
    LaunchedEffect(state.profiles) {
        if (profile.isBlank()) profile = state.profiles.firstOrNull().orEmpty()
    }

    fun generate() {
        val count = qty.toIntOrNull() ?: return
        if (count !in 1..560 || profile.isBlank() || state.generating) return
        voucherVm.generate(GenerateParams(
            qty = count, server = server, mode = mode, length = length.toIntOrNull() ?: 4,
            prefix = prefix, charset = charset, profile = profile, timeLimit = timeLimit,
            dataLimit = dataLimit, dataUnit = dataUnit, comment = comment,
        ))
    }
    fun printBatch(kind: VoucherTemplateKind, withQr: Boolean) {
        printVouchers(context, buildVoucherData(vm, state, withQr), kind, vm.voucherTemplates.load(kind), routerLogo)
    }
    val canGenerate = !state.generating && qty.toIntOrNull()?.let { it in 1..560 } == true && profile.isNotBlank()

    MikhmonScreen(title = t("_generate", "Générer"), onOpenDrawer = onOpenDrawer) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionCard(title = t("_generate", "Générer")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        qty, { qty = it.filter(Char::isDigit) },
                        label = { Text(t("_qty", "Quantité")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f),
                    )
                    SimpleDropdown(
                        t("_user_mode", "Mode"),
                        if (mode == "vc") t("_user_user", "User = User") else t("_user_pass", "User ≠ Pass"),
                        listOf("up", "vc"), { mode = it }, Modifier.weight(1f),
                    )
                }
                SimpleDropdown("Server", server, listOf("all") + state.servers, { server = it }, Modifier.fillMaxWidth())
                SimpleDropdown(t("_profile", "Profil"), profile.ifBlank { state.profiles.firstOrNull().orEmpty() }, state.profiles, { profile = it }, Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdown(t("_user_length", "Longueur"), length, listOf("3", "4", "5", "6", "7", "8"), { length = it }, Modifier.weight(1f))
                    OutlinedTextField(
                        prefix, { prefix = it.take(6) },
                        label = { Text(t("_prefix", "Préfixe")) },
                        singleLine = true, modifier = Modifier.weight(1f),
                    )
                }
                SimpleDropdown(
                    t("_character", "Caractères"),
                    charsets.first { it.first == charset }.second,
                    charsets.map { it.second },
                    { label -> charsets.firstOrNull { it.second == label }?.let { charset = it.first } },
                    Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    timeLimit, { timeLimit = it },
                    label = { Text(t("_time_limit", "Limite de temps")) },
                    supportingText = { Text("ex. 1d, 6h (vide = illimité)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        dataLimit, { dataLimit = it.filter(Char::isDigit) },
                        label = { Text(t("_data_limit", "Limite de données")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f),
                    )
                    SimpleDropdown(
                        "", if (dataUnit == 1_073_741_824L) "GB" else "MB", listOf("MB", "GB"),
                        { dataUnit = if (it == "GB") 1_073_741_824L else 1_048_576L },
                        Modifier.weight(0.6f),
                    )
                }
                OutlinedTextField(
                    comment, { comment = it },
                    label = { Text(t("_comment", "Commentaire")) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                state.error?.let { ErrorBox(it) }
                state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
                Button(enabled = canGenerate, onClick = { generate() }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (state.generating) t("_processing", "Traitement…") else t("_generate", "Générer"))
                }
            }

            SectionCard(title = t("_voucher_code", "Vérifier un voucher")) {
                OutlinedTextField(
                    statusQuery, { statusQuery = it },
                    label = { Text("Code / nom d'utilisateur") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    enabled = statusQuery.isNotBlank(),
                    onClick = { voucherVm.checkUser(statusQuery) },
                ) { Text(t("_search", "Rechercher")) }
                state.statusError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                state.statusUser?.let { user ->
                    val limitTotal = user["limit-bytes-total"]?.toLongOrNull() ?: 0
                    val used = (user["bytes-in"]?.toLongOrNull() ?: 0) + (user["bytes-out"]?.toLongOrNull() ?: 0)
                    val expired = user["limit-uptime"] == "1s" ||
                        (user["uptime"].orEmpty().isNotBlank() && user["uptime"] == user["limit-uptime"]) ||
                        (limitTotal > 0 && used >= limitTotal)
                    Text(user["name"].orEmpty(), style = MaterialTheme.typography.titleMedium)
                    KeyValueRow(t("_profile", "Profil"), user["profile"].orEmpty())
                    KeyValueRow("Uptime", RouterOsFormat.humanDuration(user["uptime"]))
                    KeyValueRow("Données", "${RouterOsFormat.formatBytes(used)} / ${if (limitTotal > 0) RouterOsFormat.formatBytes(limitTotal) else "illimité"}")
                    if (limitTotal > 0) {
                        KeyValueRow("Restant", RouterOsFormat.formatBytes((limitTotal - used).coerceAtLeast(0)))
                    }
                    user["comment"]?.takeIf { it.isNotBlank() }?.let { KeyValueRow("Commentaire", it) }
                    state.statusScheduler?.get("next-run")?.takeIf { it.isNotBlank() }
                        ?.let { KeyValueRow("Expiration (scheduler)", it) }
                    state.statusProfile?.get("on-login")?.split(",")?.let { parts ->
                        parts.getOrNull(3)?.takeIf { it.isNotBlank() }
                            ?.let { KeyValueRow(t("_validity", "Validité"), it) }
                        val price = parts.getOrNull(4)?.takeIf { it.isNotBlank() && it != "0" }
                            ?: parts.getOrNull(2)?.takeIf { it.isNotBlank() && it != "0" }
                        price?.let { KeyValueRow(t("_price", "Prix"), "${vm.activeProfile?.currency.orEmpty()} $it") }
                    }
                    KeyValueRow(
                        "Statut",
                        if (expired) t("_expired", "Expiré") else "Actif",
                    )
                }
            }

            if (state.generated.isNotEmpty()) {
                SectionCard(title = "${t("_last_generate", "Dernière génération")} · ${state.generated.size}") {
                    Text(state.batchComment, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    state.generated.forEach { voucher ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(voucher.username, style = MaterialTheme.typography.bodyMedium)
                            Text(voucher.password, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(qr, { qr = it })
                        Text(" QR code", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VoucherTemplateKind.entries.forEach { kind ->
                            OutlinedButton(onClick = { printVouchers(context, buildVoucherData(vm, state, qr), kind, vm.voucherTemplates.load(kind), routerLogo) }) {
                                Text(kind.label)
                            }
                        }
                    }
                }
            } else {
                EmptyBox(t("_no_data", "Aucun voucher généré dans cette session."), Icons.Outlined.ConfirmationNumber)
            }
        }
    }
}

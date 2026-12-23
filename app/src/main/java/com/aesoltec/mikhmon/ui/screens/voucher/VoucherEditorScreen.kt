package com.aesoltec.mikhmon.ui.screens.voucher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aesoltec.mikhmon.core.print.QrCode
import com.aesoltec.mikhmon.data.model.VoucherData
import com.aesoltec.mikhmon.data.model.VoucherTemplateConfig
import com.aesoltec.mikhmon.data.model.VoucherTemplateKind
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.components.MikhmonScreen
import com.aesoltec.mikhmon.ui.components.SectionCard
import com.aesoltec.mikhmon.ui.i18n.t

/**
 * Éditeur des gabarits de vouchers (adaptation Android de settings/vouchereditor.php) :
 * options contrôlées et aperçu, sans exécution de PHP arbitraire.
 */
@Composable
fun VoucherEditorScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    var kind by remember { mutableStateOf(VoucherTemplateKind.DEFAULT) }
    var config by remember(kind) { mutableStateOf(vm.voucherTemplates.load(kind)) }
    var message by remember { mutableStateOf<String?>(null) }
    val savedLabel = t("_saved", "Enregistré")

    MikhmonScreen(title = t("_template_editor", "Éditeur de vouchers"), onOpenDrawer = onOpenDrawer) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VoucherTemplateKind.entries.forEach { item ->
                    FilterChip(
                        selected = kind == item,
                        onClick = { kind = item; message = null },
                        label = { Text(item.label) },
                    )
                }
            }
            VoucherPreview(config)

            SectionCard(title = t("_voucher_template", "Contenu du gabarit")) {
                OutlinedTextField(
                    config.headerText,
                    { config = config.copy(headerText = it) },
                    label = { Text("Texte d'en-tête") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    config.footerText,
                    { config = config.copy(footerText = it) },
                    label = { Text("Texte de pied de page") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SectionCard(title = t("_variable", "Éléments affichés")) {
                OptionSwitch("Logo", config.showLogo) { config = config.copy(showLogo = it) }
                OptionSwitch("Numéro du voucher", config.showNumber) { config = config.copy(showNumber = it) }
                OptionSwitch("Ligne « Par AESOLTEC AFRIQUE »", config.showBrandLine) { config = config.copy(showBrandLine = it) }
                OptionSwitch("QR code", config.showQr) { config = config.copy(showQr = it) }
                OptionSwitch("Validité", config.showValidity) { config = config.copy(showValidity = it) }
                OptionSwitch("Limite de temps", config.showTimeLimit) { config = config.copy(showTimeLimit = it) }
                OptionSwitch("Limite de données", config.showDataLimit) { config = config.copy(showDataLimit = it) }
                OptionSwitch("Prix", config.showPrice) { config = config.copy(showPrice = it) }
                OptionSwitch("URL de connexion", config.showLoginUrl) { config = config.copy(showLoginUrl = it) }
                OptionSwitch("Commentaire", config.showComment) { config = config.copy(showComment = it) }
                OptionSwitch("Profil", config.showProfile) { config = config.copy(showProfile = it) }
            }

            message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    vm.voucherTemplates.save(config)
                    message = savedLabel
                }) { Text(t("_save", "Enregistrer")) }
                OutlinedButton(onClick = {
                    vm.voucherTemplates.reset(kind)
                    config = vm.voucherTemplates.load(kind)
                    message = "Gabarit réinitialisé"
                }) { Text("Réinitialiser") }
            }
        }
    }
}

@Composable
private fun OptionSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Aperçu Compose du voucher tel qu'il sera imprimé. */
@Composable
private fun VoucherPreview(config: VoucherTemplateConfig) {
    val sample = remember(config) {
        VoucherData(
            hotspotName = "Mikhmon Hotspot",
            username = "A2B3C",
            password = "A2B3C",
            profile = "1 Jour",
            timeLimit = "1d",
            dataLimit = "1.0 GB",
            price = "CFA 500",
            validity = "30d",
            comment = "vc-123-12.23.26-demo",
            dnsName = "wifi.example",
            number = 1,
            qrRequested = config.showQr,
        )
    }
    val qr = remember(config.showQr, sample.qrPayload) {
        if (config.showQr) QrCode.bitmap(sample.qrPayload, 128) else null
    }
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("MIKHMON", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(sample.hotspotName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                if (config.showNumber) Text("[1]", style = MaterialTheme.typography.bodySmall)
            }
            if (config.headerText.isNotBlank()) Text(config.headerText, style = MaterialTheme.typography.labelSmall)
            HorizontalDivider()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (sample.userMode == "vc") {
                        if (config.showBrandLine) {
                            Text("Par AESOLTEC AFRIQUE", style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                        }
                        OutlinedField(sample.username, 16.sp)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("Username", style = MaterialTheme.typography.labelSmall)
                                OutlinedField(sample.username, 14.sp)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Password", style = MaterialTheme.typography.labelSmall)
                                OutlinedField(sample.password, 14.sp)
                            }
                        }
                    }
                }
                if (qr != null) {
                    Image(qr.asImageBitmap(), contentDescription = "QR", modifier = Modifier.size(48.dp))
                }
            }
            HorizontalDivider()
            val limits = listOfNotNull(
                sample.validity.takeIf { config.showValidity },
                sample.timeLimit.takeIf { config.showTimeLimit },
                sample.dataLimit.takeIf { config.showDataLimit },
                sample.price.takeIf { config.showPrice },
            ).joinToString(" ")
            Text(limits, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
            if (config.showLoginUrl) Text("Login: http://${sample.dnsName}", style = MaterialTheme.typography.labelSmall)
            val footer = listOfNotNull(
                config.footerText.takeIf { it.isNotBlank() },
                sample.comment.takeIf { config.showComment },
                sample.profile.takeIf { config.showProfile },
            ).joinToString(" · ")
            if (footer.isNotBlank()) Text(footer, style = MaterialTheme.typography.labelSmall)
        }
    }
    Text(
        "Aperçu du gabarit ${config.kind.label}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.outline,
    )
}

@Composable
private fun OutlinedField(value: String, fontSize: androidx.compose.ui.unit.TextUnit) {
    Card(border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
        Text(
            value,
            Modifier.fillMaxWidth().padding(4.dp),
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

package com.aesoltec.mikhmon.ui.screens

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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aesoltec.mikhmon.core.discovery.DiscoveredRouter
import com.aesoltec.mikhmon.data.model.RouterProfile
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.i18n.t
import java.util.UUID

/** Création/édition d'un profil routeur, équivalent de admin.php?id=settings&router=new / session. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouterEditScreen(vm: AppViewModel, profileId: String?, discovered: DiscoveredRouter? = null, onBack: () -> Unit) {
    val existing = remember(profileId) { vm.profiles.value.firstOrNull { it.id == profileId } }
    var name by remember { mutableStateOf(existing?.name ?: discovered?.identity.orEmpty()) }
    var host by remember { mutableStateOf(existing?.host ?: discovered?.address.orEmpty()) }
    var port by remember { mutableStateOf(existing?.port?.toString() ?: discovered?.apiPort?.toString() ?: "8728") }
    var useTls by remember { mutableStateOf(existing?.useTls ?: (discovered?.apiPort == 8729)) }
    var insecureTls by remember { mutableStateOf(existing?.allowInsecureTls ?: false) }
    var username by remember { mutableStateOf(existing?.username ?: "admin") }
    var password by remember { mutableStateOf(existing?.password ?: "") }
    var hotspotName by remember { mutableStateOf(existing?.hotspotName ?: "") }
    var dnsName by remember { mutableStateOf(existing?.dnsName ?: "") }
    var currency by remember { mutableStateOf(existing?.currency ?: "CFA") }
    var interfaceName by remember { mutableStateOf(existing?.interfaceName ?: "") }
    var infoLoginPage by remember { mutableStateOf(existing?.infoLoginPage ?: "") }
    var reloadSeconds by remember { mutableStateOf(existing?.reloadSeconds?.toString() ?: "10") }
    var idleTimeout by remember { mutableStateOf(existing?.idleTimeoutMinutes?.toString() ?: "60") }
    var liveReport by remember { mutableStateOf(existing?.liveReportEnabled ?: true) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val connectedLabel = t("_connected", "Connecté au routeur")

    fun buildProfile() = RouterProfile(
        id = existing?.id ?: UUID.randomUUID().toString(),
        name = name.trim(),
        host = host.trim(),
        port = port.toIntOrNull() ?: if (useTls) 8729 else 8728,
        useTls = useTls,
        allowInsecureTls = insecureTls,
        username = username.trim(),
        password = password,
        hotspotName = hotspotName.trim(),
        dnsName = dnsName.trim(),
        currency = currency.trim(),
        interfaceName = interfaceName.trim(),
        infoLoginPage = infoLoginPage.trim(),
        reloadSeconds = reloadSeconds.toIntOrNull()?.coerceAtLeast(10) ?: 10,
        idleTimeoutMinutes = idleTimeout.toIntOrNull() ?: 0,
        liveReportEnabled = liveReport,
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) t("_add_router", "Ajouter un routeur") else t("_session_settings", "Paramètres de session")) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Retour") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            discovered?.let { Text("Découvert via ${it.source} · ${it.mac}", style = MaterialTheme.typography.bodySmall) }
            OutlinedTextField(name, { name = it }, label = { Text(t("_session_name", "Nom de la session")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(host, { host = it }, label = { Text(t("_router_ip", "Adresse IP / hôte")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    port, { port = it.filter(Char::isDigit) },
                    label = { Text(t("_port", "Port")) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(useTls, { useTls = it; if (it && port == "8728") port = "8729"; if (!it && port == "8729") port = "8728" })
                        Text(" API-SSL", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (useTls) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(insecureTls, { insecureTls = it })
                    Text(t("_allow_insecure_tls", "Accepter un certificat non vérifié (déconseillé)"), style = MaterialTheme.typography.bodySmall)
                }
                if (insecureTls) {
                    Text(
                        t("_tls_warning", "La validation du certificat sera désactivée pour ce routeur."),
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            OutlinedTextField(username, { username = it }, label = { Text(t("_api_user", "Utilisateur API")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                password, { password = it }, label = { Text(t("_api_password", "Mot de passe API")) }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(hotspotName, { hotspotName = it }, label = { Text(t("_hotspot_name", "Nom du hotspot")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(dnsName, { dnsName = it }, label = { Text(t("_dns_name", "Nom DNS")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(currency, { currency = it }, label = { Text(t("_currency", "Devise")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(interfaceName, { interfaceName = it }, label = { Text(t("_interface", "Interface")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(infoLoginPage, { infoLoginPage = it }, label = { Text(t("_info_login_page", "Page info login")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                reloadSeconds, { reloadSeconds = it.filter(Char::isDigit) },
                label = { Text(t("_auto_reload", "Rechargement automatique (secondes, min 10)")) },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                idleTimeout, { idleTimeout = it.filter(Char::isDigit) },
                label = { Text(t("_idle_timeout", "Délai d'inactivité (minutes, 0 = désactivé)")) },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(liveReport, { liveReport = it })
                Text(" ${t("_live_report", "Rapport en direct")}", style = MaterialTheme.typography.bodyMedium)
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            message?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                    Text(" $it", style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = !busy && host.isNotBlank(),
                    onClick = {
                        busy = true; error = null; message = null
                        vm.testConnection(buildProfile()) { result ->
                            busy = false
                            result.onSuccess { message = "$connectedLabel : $it" }
                                .onFailure { error = it.message ?: "Connexion impossible" }
                        }
                    },
                ) { Text(t("_test_connection", "Tester la connexion")) }
                Button(
                    enabled = !busy && name.isNotBlank() && host.isNotBlank(),
                    onClick = {
                        vm.saveProfile(buildProfile())
                        onBack()
                    },
                ) { Text(t("_save", "Enregistrer")) }
            }
        }
    }
}

package com.aesoltec.mikhmon.ui.screens.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.components.MikhmonScreen
import com.aesoltec.mikhmon.ui.components.SectionCard
import com.aesoltec.mikhmon.ui.components.VerticalSpacer
import com.aesoltec.mikhmon.ui.i18n.t
import com.aesoltec.mikhmon.ui.theme.MikhmonTheme

/** Paramètres: langue, thème, accès administrateur, délai d'inactivité. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    val language by vm.language.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    var adminUser by remember { mutableStateOf(vm.preferences.adminUsername) }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var timeout by remember { mutableStateOf(vm.preferences.sessionTimeoutMinutes.toString()) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val savedLabel = t("_saved", "Enregistré")
    val invalidLabel = t("_invalid_login", "Mot de passe incorrect")
    var logoVersion by remember { mutableIntStateOf(0) }
    val logo = remember(logoVersion, vm.activeProfile?.id) {
        vm.activeProfile?.id?.let { vm.logos.load(it) }
    }
    val pickLogo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val profile = vm.activeProfile
        if (uri != null && profile != null && vm.logos.save(profile.id, uri)) logoVersion++
    }

    MikhmonScreen(title = t("_settings", "Paramètres"), onOpenDrawer = onOpenDrawer) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionCard(title = t("_language", "Langue")) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    vm.lang.availableLanguages.forEach { lang ->
                        FilterChip(
                            selected = language == lang.code,
                            onClick = { vm.setLanguage(lang.code) },
                            label = { Text(lang.label) },
                        )
                    }
                }
            }
            SectionCard(title = t("_theme", "Thème")) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MikhmonTheme.entries.forEach { item ->
                        FilterChip(
                            selected = theme == item.key,
                            onClick = { vm.setTheme(item.key) },
                            label = { Text(item.key.replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
            }
            SectionCard(title = t("_upload_logo", "Logo du routeur")) {
                val profile = vm.activeProfile
                if (profile == null) {
                    Text("Connectez-vous à un routeur pour gérer son logo.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(profile.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    if (logo != null) {
                        Image(logo.asImageBitmap(), contentDescription = "Logo", modifier = Modifier.size(72.dp))
                    } else {
                        Text("Aucun logo personnalisé (le logo Mikhmon est utilisé).", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { pickLogo.launch("image/*") }) { Text("Choisir une image") }
                        if (logo != null) {
                            OutlinedButton(onClick = { vm.logos.delete(profile.id); logoVersion++ }) { Text(t("_delete", "Supprimer")) }
                        }
                    }
                }
            }
            SectionCard(title = t("_admin", "Administrateur Mikhmon")) {
                OutlinedTextField(
                    adminUser, { adminUser = it },
                    label = { Text(t("_username", "Nom d'utilisateur")) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    currentPassword, { currentPassword = it },
                    label = { Text(t("_current_password", "Mot de passe actuel")) },
                    singleLine = true, visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    newPassword, { newPassword = it },
                    label = { Text(t("_new_password", "Nouveau mot de passe")) },
                    singleLine = true, visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    enabled = adminUser.isNotBlank() && currentPassword.isNotBlank() && newPassword.isNotBlank(),
                    onClick = {
                        if (vm.loginAdmin(vm.preferences.adminUsername, currentPassword)) {
                            vm.preferences.adminUsername = adminUser
                            vm.preferences.setAdminPassword(newPassword)
                            currentPassword = ""; newPassword = ""
                            message = savedLabel; error = null
                        } else {
                            error = invalidLabel; message = null
                        }
                    },
                ) { Text(t("_save", "Enregistrer")) }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
            }
            SectionCard(title = t("_idle_timeout", "Délai d'inactivité")) {
                OutlinedTextField(
                    timeout, { timeout = it.filter(Char::isDigit) },
                    label = { Text("Minutes (0 = désactivé)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                Button(onClick = {
                    vm.preferences.sessionTimeoutMinutes = timeout.toIntOrNull() ?: 60
                    message = savedLabel
                }) { Text(t("_save", "Enregistrer")) }
            }
            HorizontalDivider()
            VerticalSpacer(8)
            SectionCard(title = "Mikhmon Native") {
                Text("Version 1.0.0 · Portage Android de Mikhmon 3.20", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Kotlin / Jetpack Compose · API RouterOS native, sans serveur PHP.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

@Composable
fun AboutScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    MikhmonScreen(title = t("_about", "À propos"), onOpenDrawer = onOpenDrawer) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("MIKHMON", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                "Mikhmon Native est le portage Android de Mikhmon, l'interface d'administration MikroTik Hotspot en PHP.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "Cette application communique directement avec RouterOS via l'API binaire, sans serveur web ni PHP local.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text("Version Android 1.0.0 · Mikhmon 3.20 (06-30-2021)", style = MaterialTheme.typography.bodySmall)
            Text("Licence GNU GPL v2, d'après Mikhmon par Laksamadi Guko.", style = MaterialTheme.typography.bodySmall)
            Text(
                "API RouterOS TCP 8728 / TLS 8729 · Kotlin · Jetpack Compose",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

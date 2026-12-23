package com.aesoltec.mikhmon.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aesoltec.mikhmon.R
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.components.QuickSettingsDialog
import com.aesoltec.mikhmon.ui.i18n.t

/**
 * Accès administrateur Mikhmon. Cet écran protège l'application locale,
 * indépendamment du login RouterOS; les identifiants sont configurés dans l'app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminLoginScreen(vm: AppViewModel, onLoggedIn: () -> Unit) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    val invalidLogin = t("_invalid_login", "Nom d'utilisateur ou mot de passe incorrect")

    fun submit() {
        if (vm.loginAdmin(username, password)) {
            error = null
            onLoggedIn()
        } else {
            error = invalidLogin
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("MIKHMON") },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Paramètres")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.mikhmon_logo),
                contentDescription = "Mikhmon",
                modifier = Modifier.size(96.dp).padding(top = 24.dp),
            )
            Text("MIKHMON", style = MaterialTheme.typography.headlineMedium)
            Text(
                t("_please_login", "Veuillez vous connecter"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline,
            )
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text(t("_username", "Nom d'utilisateur")) },
                singleLine = true,
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(t("_password", "Mot de passe")) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            )
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = { submit() },
                enabled = username.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            ) { Text(t("_login", "Connexion")) }
        }
    }
    if (showSettings) QuickSettingsDialog(vm, onDismiss = { showSettings = false })
}

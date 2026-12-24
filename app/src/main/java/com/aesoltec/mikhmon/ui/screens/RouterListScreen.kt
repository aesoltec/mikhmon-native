package com.aesoltec.mikhmon.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Logout
import com.aesoltec.mikhmon.core.discovery.DiscoveredRouter
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aesoltec.mikhmon.data.model.RouterProfile
import com.aesoltec.mikhmon.domain.RouterSessionState
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.components.ConfirmDialog
import com.aesoltec.mikhmon.ui.components.EmptyBox
import com.aesoltec.mikhmon.ui.components.ErrorBox
import com.aesoltec.mikhmon.ui.components.QuickSettingsDialog
import com.aesoltec.mikhmon.ui.i18n.t

/** Liste des sessions/routeurs enregistrés, équivalent de admin.php?id=sessions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouterListScreen(
    vm: AppViewModel,
    onConnected: () -> Unit,
    onEditProfile: (String?) -> Unit,
    onLogout: () -> Unit,
    onAddDiscovered: (DiscoveredRouter) -> Unit,
) {
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val session by vm.sessionState.collectAsStateWithLifecycle()
    var showDiscovery by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<RouterProfile?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("MIKHMON") },
                actions = {
                    IconButton(onClick = { showDiscovery = true }) { Icon(Icons.Outlined.Search, "Découverte réseau") }
                    IconButton(onClick = { showSettings = true }) { Icon(Icons.Outlined.Settings, "Réglages") }
                    IconButton(onClick = onLogout) { Icon(Icons.Outlined.Logout, t("_logout", "Déconnexion")) }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onEditProfile(null) },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text(t("_add_router", "Ajouter un routeur")) },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 12.dp)) {
            Text(
                t("_select_router", "Sélectionnez un routeur"),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            (session as? RouterSessionState.Failed)?.let {
                ErrorBox(it.message)
            }
            if (profiles.isEmpty()) {
                EmptyBox(t("_no_router", "Aucun routeur enregistré. Ajoutez-en un pour commencer."), Icons.Outlined.Router)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                    items(profiles, key = { it.id }) { profile ->
                        Card(
                            onClick = {
                                vm.connect(profile) { result ->
                                    if (result.isSuccess) onConnected()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = session !is RouterSessionState.Connecting,
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Router, null, tint = MaterialTheme.colorScheme.primary)
                                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                    Text(profile.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${profile.host}:${profile.port} · ${if (profile.useTls) "API-SSL" else "API"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline,
                                    )
                                    if (profile.hotspotName.isNotBlank()) {
                                        Text(profile.hotspotName, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                if (session is RouterSessionState.Connecting) {
                                    CircularProgressIndicator(Modifier.padding(8.dp), strokeWidth = 2.dp)
                                } else {
                                    IconButton(onClick = { onEditProfile(profile.id) }) { Icon(Icons.Outlined.Edit, "Modifier") }
                                    IconButton(onClick = { deleteTarget = profile }) { Icon(Icons.Outlined.Delete, "Supprimer") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showDiscovery) RouterDiscoveryDialog(profiles, onAdd = { showDiscovery = false; onAddDiscovered(it) }, onDismiss = { showDiscovery = false })
    if (showSettings) QuickSettingsDialog(vm) { showSettings = false }
    deleteTarget?.let { target ->
        ConfirmDialog(
            title = t("_delete_router", "Supprimer ce routeur ?"),
            message = "${target.name} (${target.host})",
            confirmLabel = t("_delete", "Supprimer"),
            destructive = true,
            onConfirm = { vm.deleteProfile(target.id); deleteTarget = null },
            onDismiss = { deleteTarget = null },
        )
    }
}

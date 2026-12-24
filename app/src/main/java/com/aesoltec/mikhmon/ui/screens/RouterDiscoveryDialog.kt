package com.aesoltec.mikhmon.ui.screens

import android.content.Context
import android.net.wifi.WifiManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aesoltec.mikhmon.core.discovery.DiscoveredRouter
import com.aesoltec.mikhmon.core.discovery.RouterDiscovery
import com.aesoltec.mikhmon.data.model.RouterProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun RouterDiscoveryDialog(
    profiles: List<RouterProfile>,
    onAdd: (DiscoveredRouter) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var routers by remember { mutableStateOf<List<DiscoveredRouter>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var scanJob by remember { mutableStateOf<Job?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var agentId by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }
    var range by remember { mutableStateOf("") }
    var tls by remember { mutableStateOf(false) }
    val agent = profiles.firstOrNull { it.id == agentId }

    fun scan(kind: String) {
        if (busy) return
        busy = true
        message = null
        routers = emptyList()
        fun found(router: DiscoveredRouter) {
            scope.launch {
                if (routers.none { it.mac == router.mac && it.address == router.address }) routers = routers + router
            }
        }
        scanJob = scope.launch {
            try {
                val result = when (kind) {
                    "local" -> {
                        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                        val lock = wifi?.createMulticastLock("mikhmon-discovery")?.apply { setReferenceCounted(false) }
                        try {
                            runCatching { lock?.acquire() }
                            RouterDiscovery.AgentResult(RouterDiscovery.local { found(it) })
                        } finally {
                            if (lock?.isHeld == true) lock.release()
                        }
                    }
                    "range" -> RouterDiscovery.AgentResult(RouterDiscovery.routed(range, if (tls) 8729 else 8728) { found(it) })
                    else -> RouterDiscovery.viaAgent(requireNotNull(agent), romon = kind == "romon")
                }
                if (kind != "local" && kind != "range") routers = result.routers
                message = result.warning ?: if (result.routers.isEmpty()) "Aucun résultat. Vérifiez les interfaces et le routage." else "${result.routers.size} résultat(s)."
            } catch (e: CancellationException) {
                message = "Recherche arrêtée."
                throw e
            } catch (e: Exception) {
                message = e.message ?: "Découverte impossible."
            } finally {
                busy = false
                scanJob = null
            }
        }
    }

    Dialog(
        onDismissRequest = { scanJob?.cancel(); onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize()) {
            LazyColumn(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Découverte réseau", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = { scanJob?.cancel(); onDismiss() }) { Text("Fermer") }
                    }
                    Text("MNDP local · écoute de 35 secondes", style = MaterialTheme.typography.titleSmall)
                    Button(onClick = { scan("local") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Rechercher sur le réseau local") }
                }
                item {
                    Text("Réseau routé / VPN / ZeroTier", style = MaterialTheme.typography.titleSmall)
                    Text("Indiquez une plage joignable depuis le téléphone. Seul le port API choisi sera testé.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(range, { range = it }, label = { Text("IPv4 ou CIDR, ex. 172.25.74.0/24") },
                        singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !busy)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !tls, onClick = { tls = false }, enabled = !busy, label = { Text("API 8728") })
                        FilterChip(selected = tls, onClick = { tls = true }, enabled = !busy, label = { Text("TLS 8729") })
                    }
                    Button(onClick = { scan("range") }, enabled = !busy && RouterDiscovery.routedTargets(range) != null,
                        modifier = Modifier.fillMaxWidth()) { Text("Chercher les ports accessibles") }
                    Text("Plage /24 à /32. Les résultats sont des candidats TCP à vérifier.", style = MaterialTheme.typography.bodySmall)
                }
                item {
                    Text("Via un agent enregistré", style = MaterialTheme.typography.titleSmall)
                    Box {
                        OutlinedButton(onClick = { expanded = true }, enabled = !busy && profiles.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                            Text(agent?.name ?: "Choisir un agent")
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            profiles.forEach { profile ->
                                DropdownMenuItem(text = { Text(profile.name) }, onClick = { agentId = profile.id; expanded = false })
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { scan("neighbors") }, enabled = !busy && agent != null) { Text("Voisins IP") }
                        OutlinedButton(onClick = { scan("romon") }, enabled = !busy && agent != null) { Text("RoMON") }
                    }
                }
                item {
                    if (busy) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        TextButton(onClick = { scanJob?.cancel() }) { Text("Arrêter la recherche") }
                    }
                    Text(message ?: "${routers.size} résultat(s) reçu(s)", style = MaterialTheme.typography.bodyMedium)
                }
                items(routers) { router ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(router.identity.ifBlank { router.mac.ifBlank { router.address } }, style = MaterialTheme.typography.titleSmall)
                            Text(listOf(router.source, router.address, router.mac, router.board, router.version, router.detail)
                                .filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                            if (router.address.isBlank()) Text("Renseignez une IP de gestion dans le formulaire.", style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { scanJob?.cancel(); onAdd(router) }) { Text("Ajouter ce routeur") }
                        }
                    }
                }
            }
        }
    }
}

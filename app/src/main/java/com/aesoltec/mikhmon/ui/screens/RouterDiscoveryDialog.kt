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
import com.aesoltec.mikhmon.core.discovery.DiscoveredRouter
import com.aesoltec.mikhmon.core.discovery.RouterDiscovery
import com.aesoltec.mikhmon.data.model.RouterProfile
import kotlinx.coroutines.CancellationException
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
    var message by remember { mutableStateOf<String?>(null) }
    var agentId by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }
    val agent = profiles.firstOrNull { it.id == agentId }

    fun scan(kind: String) {
        scope.launch {
            busy = true
            message = null
            routers = emptyList()
            try {
                val result = if (kind == "local") {
                    val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                    val lock = wifi?.createMulticastLock("mikhmon-discovery")?.apply { setReferenceCounted(false) }
                    try {
                        runCatching { lock?.acquire() }
                        RouterDiscovery.AgentResult(RouterDiscovery.local())
                    } finally {
                        if (lock?.isHeld == true) lock.release()
                    }
                } else {
                    RouterDiscovery.viaAgent(requireNotNull(agent), romon = kind == "romon")
                }
                routers = result.routers
                message = result.warning ?: if (routers.isEmpty()) "Aucun routeur découvert." else "${routers.size} routeur(s) découvert(s)."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = e.message ?: "Découverte impossible."
            } finally {
                busy = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Découverte réseau") },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Découverte locale MNDP sur Wi-Fi ou Ethernet.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = { scan("local") }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Rechercher sur le réseau local") }
                Text("Via un routeur enregistré et accessible par IP ou VPN", style = MaterialTheme.typography.bodySmall)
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
                    OutlinedButton(onClick = { scan("neighbors") }, enabled = !busy && agent != null, modifier = Modifier.weight(1f)) { Text("Voisins IP") }
                    OutlinedButton(onClick = { scan("romon") }, enabled = !busy && agent != null, modifier = Modifier.weight(1f)) { Text("RoMON") }
                }
                Text("RoMON nécessite un agent configuré. Pour ajouter un résultat sans IP, renseignez son adresse de gestion.", style = MaterialTheme.typography.bodySmall)
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 250.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(routers) { router ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp)) {
                                Text(router.identity.ifBlank { router.mac.ifBlank { router.address } }, style = MaterialTheme.typography.titleSmall)
                                Text(listOf(router.address, router.mac, router.board, router.version, router.detail).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { onAdd(router) }) { Text("Ajouter ce routeur") }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Fermer") } },
    )
}

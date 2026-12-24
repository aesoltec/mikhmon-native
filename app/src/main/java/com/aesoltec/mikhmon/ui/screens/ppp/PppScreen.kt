package com.aesoltec.mikhmon.ui.screens.ppp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.components.SimpleDropdown
import com.aesoltec.mikhmon.ui.components.MikhmonScreen
import kotlinx.coroutines.launch

private enum class PppTab(val label: String, val path: String) {
    SECRETS("Utilisateurs", "/ppp/secret"),
    PROFILES("Profils", "/ppp/profile"),
    ACTIVE("Actifs", "/ppp/active")
}

internal fun pppExpiryEvent(name: String): String {
    require(name.matches(Regex("[A-Za-z0-9_.-]+"))) {
        "Pour une expiration planifiée, utilisez un nom composé de lettres, chiffres, point, tiret ou underscore"
    }
    return "/ppp secret set disabled=yes [find where name=\"$name\"]; /system scheduler disable [find where name=\"$name\" comment=\"mikhmon-native-ppp\"]; /ppp active remove [find where name=\"$name\"]"
}

internal fun pppDurationSeconds(value: String): Long? = try {
    val clock = Regex("(?:(\\d+)d )?(\\d{1,3}):([0-5]\\d):([0-5]\\d)").matchEntire(value)
    val seconds = if (clock != null) {
        val (days, hours, minutes, secs) = clock.destructured
        Math.addExact(Math.multiplyExact(days.ifEmpty { "0" }.toLong(), 86400L),
            hours.toLong() * 3600 + minutes.toLong() * 60 + secs.toLong())
    } else {
        val parts = Regex("(\\d+)([wdhms])").findAll(value).toList()
        if (parts.joinToString("") { it.value } != value || parts.isEmpty() ||
            parts.map { it.groupValues[2] }.distinct().size != parts.size) 0L
        else parts.fold(0L) { total, part ->
            val factor = mapOf("w" to 604800L, "d" to 86400L, "h" to 3600L, "m" to 60L, "s" to 1L)
            Math.addExact(total, Math.multiplyExact(part.groupValues[1].toLong(), factor.getValue(part.groupValues[2])))
        }
    }
    seconds.takeIf { it in 1..315360000L }
} catch (_: Exception) { null }

internal fun pppDeadline(date: String, time: String, duration: String): Pair<String, String> {
    val legacy = java.time.format.DateTimeFormatterBuilder().parseCaseInsensitive()
        .appendPattern("MMM/dd/yyyy").toFormatter(java.util.Locale.US)
    val iso = Regex("\\d{4}-\\d{2}-\\d{2}").matches(date)
    val day = java.time.LocalDate.parse(date, if (iso) java.time.format.DateTimeFormatter.ISO_LOCAL_DATE else legacy)
    val deadline = day.atTime(java.time.LocalTime.parse(time)).plusSeconds(
        requireNotNull(pppDurationSeconds(duration)) { "Durée invalide" })
    val outDate = deadline.toLocalDate().format(if (iso) java.time.format.DateTimeFormatter.ISO_LOCAL_DATE else legacy)
    return (if (iso) outDate else outDate.lowercase(java.util.Locale.US)) to
        deadline.toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"))
}

internal fun validPppInterval(value: String): Boolean = pppDurationSeconds(value) != null

@Composable
fun PppScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(PppTab.SECRETS) }
    var rows by remember { mutableStateOf(emptyList<Map<String, String>>()) }
    var profiles by remember { mutableStateOf(emptyList<String>()) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Map<String, String>?>(null) }
    var deleting by remember { mutableStateOf<Map<String, String>?>(null) }
    var query by remember { mutableStateOf("") }
    suspend fun refresh() {
        val selected = tab
        val result = vm.session.command("${selected.path}/print")
        val names = vm.session.command("/ppp/profile/print").mapNotNull { it["name"] }
        if (tab == selected) { rows = result; profiles = names }
    }
    LaunchedEffect(tab) {
        busy = true
        try { refresh(); error = null } catch (e: Exception) { error = e.message }
        finally { busy = false }
    }
    fun action(block: suspend () -> Unit) {
        scope.launch {
            busy = true
            error = null
            try { block(); refresh() } catch (e: Exception) { error = e.message ?: "Erreur RouterOS" }
            finally { busy = false }
        }
    }
    MikhmonScreen("PPPoE / PPP", onOpenDrawer) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PppTab.entries.forEach { option ->
                    FilterChip(selected = tab == option, onClick = {
                        rows = emptyList(); query = ""; tab = option
                    }, label = { Text(option.label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tab != PppTab.ACTIVE) Button(onClick = { editing = emptyMap() }, enabled = !busy) { Text("Ajouter") }
                OutlinedButton(onClick = { action {} }, enabled = !busy) { Text("Actualiser") }
            }
            OutlinedTextField(query, { query = it }, label = { Text("Rechercher") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            val filtered = rows.filter { row -> listOf("name", "profile", "service", "caller-id").any { row[it]?.contains(query, true) == true } }
            Text("${filtered.size} élément(s)")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered, key = { it[".id"] ?: it.hashCode() }) { row ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(row["name"].orEmpty().ifBlank { row["user"].orEmpty() }, style = MaterialTheme.typography.titleMedium)
                            Text(listOf("profile", "service", "rate-limit", "address", "uptime", "comment")
                                .mapNotNull { key -> row[key]?.takeIf { it.isNotBlank() }?.let { "$key: $it" } }.joinToString(" · "))
                            Row {
                                if (tab != PppTab.ACTIVE) {
                                    TextButton(onClick = { editing = row }, enabled = !busy) { Text("Modifier") }
                                    if (tab == PppTab.SECRETS) TextButton(onClick = {
                                        val path = tab.path
                                        action { vm.session.command("$path/set", "=.id=${row[".id"]}", "=disabled=${if (row["disabled"] == "true") "no" else "yes"}") }
                                    }, enabled = !busy) { Text(if (row["disabled"] == "true") "Activer" else "Désactiver") }
                                }
                                TextButton(onClick = { deleting = row }, enabled = !busy) {
                                    Text(if (tab == PppTab.ACTIVE) "Déconnecter" else "Supprimer")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    editing?.let { original ->
        PppEditor(tab, original, profiles, onDismiss = { editing = null }) { fields, interval ->
            val selected = tab
            editing = null
            action {
                val name = fields.getValue("name")
                val id = original[".id"]
                val words = fields.map { (key, value) -> "=$key=$value" }
                if (id == null) {
                    if (interval.isNotBlank()) {
                        pppExpiryEvent(name)
                        require(validPppInterval(interval)) { "Durée invalide" }
                        require(vm.session.command("/system/scheduler/print", "?name=$name").isEmpty()) { "Un scheduler porte déjà ce nom" }
                    }
                    val clock = if (interval.isNotBlank()) vm.session.command("/system/clock/print").firstOrNull().orEmpty() else emptyMap()
                    if (interval.isNotBlank()) require(!clock["date"].isNullOrBlank() && !clock["time"].isNullOrBlank()) { "Horloge du routeur indisponible" }
                    val deadline = if (interval.isNotBlank()) pppDeadline(clock.getValue("date"), clock.getValue("time"), interval) else null
                    vm.session.command(listOf("${selected.path}/add") + words)
                    if (interval.isNotBlank()) {
                        try {
                            vm.session.command("/system/scheduler/add", "=name=$name", "=start-date=${requireNotNull(deadline).first}",
                                "=start-time=${deadline.second}", "=interval=0s",
                                "=on-event=${pppExpiryEvent(name)}", "=comment=mikhmon-native-ppp", "=disabled=no")
                        } catch (e: Exception) {
                            error("Utilisateur créé sans expiration planifiée. Vérifiez le scheduler : ${e.message}")
                        }
                    }
                } else {
                    if (selected == PppTab.SECRETS && name != original["name"]) {
                        require(vm.session.command("/system/scheduler/print", "?name=${original["name"]}").isEmpty()) {
                            "Renommage refusé : un scheduler utilise ce nom"
                        }
                    }
                    vm.session.command(listOf("${selected.path}/set", "=.id=$id") + words)
                }
            }
        }
    }
    deleting?.let { row ->
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Confirmer ?") },
            text = { Text(row["name"] ?: row["user"].orEmpty()) },
            confirmButton = { TextButton(onClick = {
                val selected = tab
                deleting = null
                action {
                    vm.session.command("${selected.path}/remove", "=.id=${row[".id"]}")
                    if (selected == PppTab.SECRETS) {
                        vm.session.command("/system/scheduler/print", "?name=${row["name"]}", "?comment=mikhmon-native-ppp")
                            .mapNotNull { it[".id"] }.forEach { vm.session.command("/system/scheduler/remove", "=.id=$it") }
                    }
                }
            }) { Text("Confirmer") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Annuler") } })
    }
}

@Composable
private fun PppEditor(tab: PppTab, row: Map<String, String>, profiles: List<String>,
    onDismiss: () -> Unit, onSave: (Map<String, String>, String) -> Unit) {
    val keys = if (tab == PppTab.SECRETS) listOf("name", "password", "service", "caller-id", "profile")
        else listOf("name", "local-address", "remote-address", "bridge", "rate-limit", "only-one",
            "incoming-filter", "outgoing-filter", "address-list", "dns-server", "wins-server", "change-tcp-mss", "use-upnp")
    val fields = remember(row, tab) { mutableStateMapOf<String, String>().apply {
        keys.forEach { put(it, row[it].orEmpty()) }
        if (row.isEmpty() && tab == PppTab.SECRETS) {
            put("service", "pppoe"); put("profile", profiles.firstOrNull().orEmpty())
        }
    } }
    val changed = remember(row, tab) { mutableStateMapOf<String, Boolean>() }
    var interval by remember(row) { mutableStateOf("") }
    val validInterval = interval.isBlank() || validPppInterval(interval) &&
        fields["name"].orEmpty().matches(Regex("[A-Za-z0-9_.-]+"))
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (row.isEmpty()) "Ajouter" else "Modifier") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                keys.forEach { key ->
                    val options = when (key) {
                        "service" -> listOf("any", "pppoe", "l2tp", "pptp", "sstp", "ovpn", "async")
                        "profile" -> profiles
                        "only-one", "change-tcp-mss" -> listOf("default", "yes", "no")
                        "use-upnp" -> listOf("yes", "no")
                        else -> emptyList()
                    }
                    if (options.isNotEmpty()) {
                        SimpleDropdown(key, fields[key].orEmpty(), (options + listOf(fields[key].orEmpty())).filter { it.isNotBlank() }.distinct(),
                            { fields[key] = it; changed[key] = true }, Modifier.fillMaxWidth())
                    } else OutlinedTextField(fields[key].orEmpty(), { fields[key] = it; changed[key] = true },
                        label = { Text(key) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        visualTransformation = if (key == "password") PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None)
                }
                if (tab == PppTab.SECRETS && row.isEmpty()) {
                    OutlinedTextField(interval, { interval = it.trim() }, label = { Text("Expiration facultative") },
                        supportingText = { Text("Ex. 1d ou 12:00:00. Désactive le compte à échéance.") },
                        isError = !validInterval, singleLine = true)
                }
                if (tab == PppTab.SECRETS && row.isNotEmpty()) Text("Les échéances existantes restent inchangées.")
            }
        },
        confirmButton = { TextButton(enabled = fields["name"].orEmpty().isNotBlank() && validInterval, onClick = {
            val result = fields.filter { (key, value) ->
                value.isNotBlank() || (row.isNotEmpty() && changed[key] == true)
            }.filterKeys { it != "password" || row.isEmpty() || changed[it] == true }
            onSave(result, interval)
        }) { Text("Enregistrer") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } })
}

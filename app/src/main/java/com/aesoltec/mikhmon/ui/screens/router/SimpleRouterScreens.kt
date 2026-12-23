package com.aesoltec.mikhmon.ui.screens.router

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.i18n.t

private const val ACTIVE_PATH = "/ip/hotspot/active/print"
private const val HOSTS_PATH = "/ip/hotspot/host/print"
private const val COOKIES_PATH = "/ip/hotspot/cookie/print"
private const val BINDINGS_PATH = "/ip/hotspot/ip-binding/print"
private const val LOG_PATH = "/log/print"
private const val DHCP_PATH = "/ip/dhcp-server/lease/print"
private const val SCHEDULER_PATH = "/system/scheduler/print"

@Composable
fun ActiveScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    RouterTableScreen(
        vm = vm, title = t("_hotspot_active", "Sessions actives"), path = ACTIVE_PATH, onOpenDrawer = onOpenDrawer,
        searchFields = listOf("user", "address", "mac-address", "server", "comment"),
        titleOf = { it["user"] ?: "-" },
        subtitleOf = { row ->
            listOfNotNull(
                row["address"], row["mac-address"], row["server"]?.let { "srv: $it" },
                row["uptime"]?.let { "up: $it" },
            ).joinToString(" · ").ifBlank { null }
        },
        actions = listOf(
            RowAction(
                label = t("_disconnect", "Déconnecter"),
                icon = Icons.Outlined.PowerSettingsNew,
                destructive = true,
                confirmation = t("_disconnect_session", "Déconnecter cette session ?"),
                confirmationDetail = { it["user"].orEmpty() },
                custom = { session, row ->
                    val user = row["user"].orEmpty()
                    if (user.isNotBlank()) {
                        session.command("/ip/hotspot/cookie/print", "?user=$user").mapNotNull { it[".id"] }
                            .forEach { session.command("/ip/hotspot/cookie/remove", "=.id=$it") }
                    }
                    row[".id"]?.let { session.command("/ip/hotspot/active/remove", "=.id=$it") }
                },
                successMessage = "Session déconnectée",
            ),
        ),
    )
}

@Composable
fun HostsScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    var filter by remember { mutableStateOf("all") }
    val attributes = when (filter) {
        "authorized" -> listOf("?authorized=yes")
        "bypassed" -> listOf("?bypassed=yes")
        else -> emptyList()
    }
    RouterTableScreen(
        vm = vm, title = t("_hosts", "Hôtes"), path = HOSTS_PATH, onOpenDrawer = onOpenDrawer,
        attributes = attributes,
        searchFields = listOf("mac-address", "address", "to-address", "server", "comment"),
        titleOf = { it["mac-address"] ?: it["address"] ?: "-" },
        subtitleOf = { row ->
            listOfNotNull(
                row["address"], row["to-address"], row["server"],
                row["authorized"]?.let { "autorisé: $it" }, row["bypassed"]?.let { "bypass: $it" },
            ).joinToString(" · ").ifBlank { null }
        },
        leadingContent = {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("all" to t("_all", "Tous"), "authorized" to "Autorisés", "bypassed" to "Bypassés").forEach { (key, label) ->
                    FilterChip(selected = filter == key, onClick = { filter = key }, label = { Text(label) })
                }
            }
        },
        actions = listOf(
            RowAction(
                label = t("_delete", "Supprimer"), icon = Icons.Outlined.Delete, destructive = true,
                confirmation = t("_delete_host", "Supprimer cet hôte ?"),
                confirmationDetail = { it["mac-address"] ?: it["address"].orEmpty() },
                commands = { row -> row[".id"]?.let { listOf(listOf("/ip/hotspot/host/remove", "=.id=$it")) } ?: emptyList() },
                successMessage = "Hôte supprimé",
            ),
        ),
    )
}

@Composable
fun CookiesScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    RouterTableScreen(
        vm = vm, title = t("_hotspot_cookies", "Cookies"), path = COOKIES_PATH, onOpenDrawer = onOpenDrawer,
        searchFields = listOf("user", "mac-address", "domain"),
        titleOf = { it["user"] ?: it["domain"] ?: "-" },
        subtitleOf = { row -> listOfNotNull(row["mac-address"], row["domain"], row["expires-in"]?.let { "expire: $it" }).joinToString(" · ").ifBlank { null } },
        actions = listOf(
            RowAction(
                label = t("_delete", "Supprimer"), icon = Icons.Outlined.Delete, destructive = true,
                confirmation = t("_delete_cookie", "Supprimer ce cookie ?"),
                confirmationDetail = { it["user"] ?: it["domain"].orEmpty() },
                commands = { row -> row[".id"]?.let { listOf(listOf("/ip/hotspot/cookie/remove", "=.id=$it")) } ?: emptyList() },
                successMessage = "Cookie supprimé",
            ),
        ),
    )
}

@Composable
fun BindingsScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    RouterTableScreen(
        vm = vm, title = t("_ip_bindings", "Bindings IP"), path = BINDINGS_PATH, onOpenDrawer = onOpenDrawer,
        searchFields = listOf("mac-address", "address", "to-address", "server", "comment"),
        titleOf = { it["comment"] ?: it["mac-address"] ?: it["address"] ?: "-" },
        subtitleOf = { row -> listOfNotNull(row["mac-address"], row["address"], row["to-address"], row["server"]).joinToString(" · ").ifBlank { null } },
        actions = listOf(
            RowAction(
                label = t("_enable", "Activer"), icon = Icons.Outlined.LockOpen,
                commands = { row -> row[".id"]?.let { listOf(listOf("/ip/hotspot/ip-binding/set", "=.id=$it", "=disabled=no")) } ?: emptyList() },
                successMessage = "Binding activé",
            ),
            RowAction(
                label = t("_disable", "Désactiver"), icon = Icons.Outlined.Lock,
                commands = { row -> row[".id"]?.let { listOf(listOf("/ip/hotspot/ip-binding/set", "=.id=$it", "=disabled=yes")) } ?: emptyList() },
                successMessage = "Binding désactivé",
            ),
            RowAction(
                label = t("_delete", "Supprimer"), icon = Icons.Outlined.Delete, destructive = true,
                confirmation = t("_delete_binding", "Supprimer ce binding ?"),
                confirmationDetail = { it["mac-address"] ?: it["address"].orEmpty() },
                custom = { session, row ->
                    val mac = row["mac-address"].orEmpty()
                    val address = row["address"].orEmpty()
                    if (mac.isNotBlank()) {
                        session.command("/queue/simple/print", "?name=$mac").mapNotNull { it[".id"] }
                            .forEach { session.command("/queue/simple/remove", "=.id=$it") }
                        session.command("/system/scheduler/print", "?name=$mac").mapNotNull { it[".id"] }
                            .forEach { session.command("/system/scheduler/remove", "=.id=$it") }
                    }
                    if (address.isNotBlank()) {
                        session.command("/ip/arp/print", "?address=$address").mapNotNull { it[".id"] }
                            .forEach { session.command("/ip/arp/remove", "=.id=$it") }
                        session.command("/ip/dhcp-server/lease/print", "?address=$address").mapNotNull { it[".id"] }
                            .forEach { session.command("/ip/dhcp-server/lease/remove", "=.id=$it") }
                    }
                    row[".id"]?.let { session.command("/ip/hotspot/ip-binding/remove", "=.id=$it") }
                },
                successMessage = "Binding supprimé",
            ),
        ),
    )
}

@Composable
fun LogScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    RouterTableScreen(
        vm = vm, title = t("_hotspot_log", "Journal hotspot"), path = LOG_PATH, onOpenDrawer = onOpenDrawer,
        attributes = listOf("?topics=hotspot,info,debug"),
        searchFields = listOf("message", "topics", "time"),
        titleOf = { it["message"] ?: it["topics"] ?: "-" },
        subtitleOf = { row -> listOfNotNull(row["time"], row["topics"]).joinToString(" · ").ifBlank { null } },
        actions = emptyList(),
    )
}

@Composable
fun DhcpLeasesScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    RouterTableScreen(
        vm = vm, title = t("_dhcp_leases", "Baux DHCP"), path = DHCP_PATH, onOpenDrawer = onOpenDrawer,
        searchFields = listOf("address", "mac-address", "server", "host-name", "status", "comment"),
        titleOf = { it["address"] ?: it["mac-address"] ?: "-" },
        subtitleOf = { row ->
            listOfNotNull(
                row["mac-address"], row["host-name"], row["server"],
                row["status"]?.let { "statut: $it" },
            ).joinToString(" · ").ifBlank { null }
        },
        actions = emptyList(),
    )
}

@Composable
fun SchedulerScreen(vm: AppViewModel, onOpenDrawer: () -> Unit) {
    RouterTableScreen(
        vm = vm, title = t("_system_scheduler", "Scheduler"), path = SCHEDULER_PATH, onOpenDrawer = onOpenDrawer,
        searchFields = listOf("name", "comment", "on-event", "interval"),
        titleOf = { it["name"] ?: "-" },
        subtitleOf = { row ->
            listOfNotNull(
                row["interval"]?.let { "toutes les $it" },
                row["next-run"]?.let { "prochain: $it" },
                row["run-count"]?.let { "exécutions: $it" },
                row["comment"]?.takeIf { it.isNotBlank() },
            ).joinToString(" · ").ifBlank { null }
        },
        actions = listOf(
            RowAction(
                label = t("_enable", "Activer"), icon = Icons.Outlined.LockOpen,
                commands = { row -> row[".id"]?.let { listOf(listOf("/system/scheduler/set", "=.id=$it", "=disabled=no")) } ?: emptyList() },
                successMessage = "Scheduler activé",
            ),
            RowAction(
                label = t("_disable", "Désactiver"), icon = Icons.Outlined.Lock,
                commands = { row -> row[".id"]?.let { listOf(listOf("/system/scheduler/set", "=.id=$it", "=disabled=yes")) } ?: emptyList() },
                successMessage = "Scheduler désactivé",
            ),
            RowAction(
                label = t("_delete", "Supprimer"), icon = Icons.Outlined.Delete, destructive = true,
                confirmation = t("_delete_scheduler", "Supprimer ce scheduler ?"),
                confirmationDetail = { it["name"].orEmpty() },
                commands = { row -> row[".id"]?.let { listOf(listOf("/system/scheduler/remove", "=.id=$it")) } ?: emptyList() },
                successMessage = "Scheduler supprimé",
            ),
        ),
    )
}

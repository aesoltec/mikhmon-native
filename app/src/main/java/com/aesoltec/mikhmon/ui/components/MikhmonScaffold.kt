package com.aesoltec.mikhmon.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Money
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.aesoltec.mikhmon.ui.i18n.t
import com.aesoltec.mikhmon.ui.navigation.Routes

private data class DrawerEntry(val route: String, val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MikhmonScreen(
    title: String,
    onOpenDrawer: () -> Unit,
    actions: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onOpenDrawer) {
                        Icon(androidx.compose.material.icons.Icons.Outlined.ListAlt, "Menu")
                    }
                },
                actions = { actions() },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
        floatingActionButton = floatingActionButton,
        content = content,
    )
}

/** Menu latéral reprenant l'arborescence du menu PHP Mikhmon. */
@Composable
fun MikhmonDrawer(
    profileName: String,
    identity: String,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onEditProfile: () -> Unit,
    onDisconnect: () -> Unit,
) {
    ModalDrawerSheet {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("MIKHMON", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Text(identity.ifBlank { profileName }, style = MaterialTheme.typography.bodyMedium)
                Text(profileName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
            Divider()
            entry(Routes.DASHBOARD, t("_dashboard", "Tableau de bord"), Icons.Outlined.Dashboard, currentRoute, onNavigate)
            DrawerGroup("Hotspot", Icons.Outlined.Wifi, currentRoute in setOf(Routes.USERS, Routes.USERS_ADD, Routes.PROFILES, Routes.PROFILES_ADD, Routes.ACTIVE, Routes.HOSTS, Routes.BINDINGS, Routes.COOKIES)) {
                DrawerGroup(t("_users", "Utilisateurs"), Icons.Outlined.People, currentRoute in setOf(Routes.USERS, Routes.USERS_ADD), nested = true) {
                    entry(Routes.USERS, t("_user_list", "Liste des utilisateurs"), Icons.Outlined.ListAlt, currentRoute, onNavigate, true)
                    entry(Routes.USERS_ADD, t("_add_user", "Ajouter un utilisateur"), Icons.Outlined.People, currentRoute, onNavigate, true)
                    entry(Routes.VOUCHER_GENERATE, t("_generate", "Générer"), Icons.Outlined.ConfirmationNumber, currentRoute, onNavigate, true)
                }
                DrawerGroup(t("_user_profile", "Profil utilisateur"), Icons.Outlined.PieChart, currentRoute in setOf(Routes.PROFILES, Routes.PROFILES_ADD), nested = true) {
                    entry(Routes.PROFILES, t("_user_profile_list", "Liste des profils"), Icons.Outlined.ListAlt, currentRoute, onNavigate, true)
                    entry(Routes.PROFILES_ADD, t("_add_user_profile", "Ajouter un profil"), Icons.Outlined.Edit, currentRoute, onNavigate, true)
                }
                entry(Routes.ACTIVE, t("_hotspot_active", "Actifs"), Icons.Outlined.Wifi, currentRoute, onNavigate, true)
                entry(Routes.HOSTS, t("_hosts", "Hôtes"), Icons.Outlined.Laptop, currentRoute, onNavigate, true)
                entry(Routes.BINDINGS, t("_ip_bindings", "Liaisons IP"), Icons.Outlined.Book, currentRoute, onNavigate, true)
                entry(Routes.COOKIES, t("_hotspot_cookies", "Cookies"), Icons.Outlined.HourglassEmpty, currentRoute, onNavigate, true)
            }
            entry(Routes.PPP, "PPPoE / PPP", Icons.Outlined.Router, currentRoute, onNavigate)
            entry(Routes.QUICK_PRINT, t("_quick_print", "Quick Print"), Icons.Outlined.Print, currentRoute, onNavigate)
            entry(Routes.VOUCHERS, t("_vouchers", "Bons"), Icons.Outlined.ConfirmationNumber, currentRoute, onNavigate)
            DrawerGroup(t("_log", "Journal"), Icons.Outlined.ListAlt, currentRoute in setOf(Routes.LOG, Routes.USER_LOG)) {
                entry(Routes.LOG, t("_hotspot_log", "Journal du hotspot"), Icons.Outlined.Wifi, currentRoute, onNavigate, true)
                entry(Routes.USER_LOG, t("_user_log", "Journal des utilisateurs"), Icons.Outlined.People, currentRoute, onNavigate, true)
            }
            DrawerGroup(t("_system", "Système"), Icons.Outlined.Settings, currentRoute == Routes.SCHEDULER) {
                entry(Routes.SCHEDULER, t("_system_scheduler", "Planificateur"), Icons.Outlined.Schedule, currentRoute, onNavigate, true)
            }
            entry(Routes.DHCP, t("_dhcp_leases", "Baux DHCP"), Icons.Outlined.Router, currentRoute, onNavigate)
            entry(Routes.TRAFFIC, t("_traffic_monitor", "Monitor trafic"), Icons.Outlined.ShowChart, currentRoute, onNavigate)
            entry(Routes.REPORTS, t("_report", "Rapports"), Icons.Outlined.Money, currentRoute, onNavigate)
            DrawerGroup(t("_settings", "Paramètres"), Icons.Outlined.Settings, currentRoute in setOf(Routes.SETTINGS, Routes.VOUCHER_EDITOR)) {
                entry(Routes.SETTINGS, t("_session_settings", "Paramètres de la session"), Icons.Outlined.Settings, currentRoute, onNavigate, true)
                entry(Routes.VOUCHER_EDITOR, t("_template_editor", "Éditeur de modèles"), Icons.Outlined.Edit, currentRoute, onNavigate, true)
            }
            entry(Routes.ABOUT, t("_about", "À propos"), Icons.Outlined.Info, currentRoute, onNavigate)
            NavigationDrawerItem(
                label = { Text(t("_session_settings", "Paramètres de session")) },
                icon = { Icon(Icons.Outlined.Print, null, Modifier.size(20.dp)) },
                selected = false,
                onClick = onEditProfile,
                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
            )
            NavigationDrawerItem(
                label = { Text(t("_logout", "Déconnexion")) },
                icon = { Icon(Icons.AutoMirrored.Outlined.Logout, null, Modifier.size(20.dp)) },
                selected = false,
                onClick = onDisconnect,
                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DrawerSection(title: String) {
    if (title.isNotBlank()) {
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 28.dp, top = 12.dp, bottom = 4.dp),
        )
    }
}

@Composable
private fun DrawerGroup(title: String, icon: ImageVector, selected: Boolean, nested: Boolean = false, content: @Composable () -> Unit) {
    var expanded by rememberSaveable(selected) { mutableStateOf(selected) }
    Row(
        Modifier.fillMaxWidth().clickable { expanded = !expanded }
            .heightIn(min = 42.dp).padding(start = if (nested) 28.dp else 12.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, Modifier.size(18.dp))
    }
    if (expanded) content()
}

@Composable
private fun entry(
    route: String,
    label: String,
    icon: ImageVector,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    nested: Boolean = false,
) {
    val selected = currentRoute == route || (route == Routes.USERS && currentRoute == Routes.USERS_ADD) ||
        (route == Routes.PROFILES && currentRoute == Routes.PROFILES_ADD)
    Row(
        Modifier.fillMaxWidth()
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
            .clickable { onNavigate(route) }.heightIn(min = 42.dp)
            .padding(start = if (nested) 32.dp else 12.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

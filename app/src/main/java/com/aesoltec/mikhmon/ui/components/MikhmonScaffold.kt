package com.aesoltec.mikhmon.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
            DrawerSection("")
            entry(Routes.DASHBOARD, t("_dashboard", "Tableau de bord"), Icons.Outlined.Dashboard, currentRoute, onNavigate)
            DrawerSection("Hotspot")
            entry(Routes.USERS, t("_users", "Utilisateurs"), Icons.Outlined.People, currentRoute, onNavigate)
            entry(Routes.PROFILES, t("_user_profile", "Profils utilisateurs"), Icons.Outlined.PieChart, currentRoute, onNavigate)
            entry(Routes.ACTIVE, t("_hotspot_active", "Actifs"), Icons.Outlined.Wifi, currentRoute, onNavigate)
            entry(Routes.HOSTS, t("_hosts", "Hôtes"), Icons.Outlined.Laptop, currentRoute, onNavigate)
            entry(Routes.BINDINGS, t("_ip_bindings", "Bindings IP"), Icons.Outlined.Book, currentRoute, onNavigate)
            entry(Routes.COOKIES, t("_hotspot_cookies", "Cookies"), Icons.Outlined.HourglassEmpty, currentRoute, onNavigate)
            entry(Routes.VOUCHERS, t("_vouchers", "Vouchers"), Icons.Outlined.ConfirmationNumber, currentRoute, onNavigate)
            entry(Routes.QUICK_PRINT, t("_quick_print", "Quick Print"), Icons.Outlined.Print, currentRoute, onNavigate)
            DrawerSection("")
            entry(Routes.LOG, t("_hotspot_log", "Journal hotspot"), Icons.Outlined.ListAlt, currentRoute, onNavigate)
            entry(Routes.DHCP, t("_dhcp_leases", "Baux DHCP"), Icons.Outlined.Router, currentRoute, onNavigate)
            entry(Routes.SCHEDULER, t("_system_scheduler", "Scheduler"), Icons.Outlined.Schedule, currentRoute, onNavigate)
            entry(Routes.TRAFFIC, t("_traffic_monitor", "Monitor trafic"), Icons.Outlined.ShowChart, currentRoute, onNavigate)
            entry(Routes.REPORTS, t("_report", "Rapports"), Icons.Outlined.Money, currentRoute, onNavigate)
            Divider()
            entry(Routes.VOUCHER_EDITOR, t("_template_editor", "Éditeur de vouchers"), Icons.Outlined.Edit, currentRoute, onNavigate)
            entry(Routes.SETTINGS, t("_settings", "Paramètres"), Icons.Outlined.Settings, currentRoute, onNavigate)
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
private fun entry(
    route: String,
    label: String,
    icon: ImageVector,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(label) },
        icon = { Icon(icon, null, Modifier.size(20.dp)) },
        selected = currentRoute == route,
        onClick = { onNavigate(route) },
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
    )
}

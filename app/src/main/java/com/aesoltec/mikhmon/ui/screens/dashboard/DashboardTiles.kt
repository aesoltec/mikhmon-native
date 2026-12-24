package com.aesoltec.mikhmon.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.aesoltec.mikhmon.ui.theme.LocalMikhmonColors
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.aesoltec.mikhmon.ui.i18n.t
import com.aesoltec.mikhmon.ui.navigation.Routes

@Composable
internal fun SystemTiles(state: DashboardViewModel.UiState) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SystemTile(Icons.Outlined.DateRange, t("_system_date_time", "Date et heure"),
            "${state.clock["date"].orEmpty()} ${state.clock["time"].orEmpty()}",
            "Uptime : ${com.aesoltec.mikhmon.core.util.RouterOsFormat.humanDuration(state.resource["uptime"])}")
        SystemTile(Icons.Outlined.Info, state.identity.ifBlank { "MikroTik" },
            "${t("_board_name", "Carte")} : ${state.resource["board-name"].orEmpty()}",
            "RouterOS : ${state.resource["version"].orEmpty()}")
        SystemTile(Icons.Outlined.Storage, t("_resource", "Ressources"),
            "CPU : ${state.resource["cpu-load"].orEmpty()} %",
            "${t("_free_memory", "Mémoire")} : ${com.aesoltec.mikhmon.core.util.RouterOsFormat.formatBytes(state.resource["free-memory"])}")
    }
}

@Composable
private fun SystemTile(icon: ImageVector, title: String, detail: String, extra: String) {
    Row(Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, null, Modifier.size(26.dp), tint = MaterialTheme.colorScheme.primary)
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall)
            Text(extra, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Les quatre raccourcis colorés de dashboard/home.php. */
@Composable
internal fun HotspotTiles(active: Int, users: Int, navigate: (String) -> Unit) {
    val header = LocalMikhmonColors.current.theme.panelHeader
    val foreground = if (header.luminance() > 0.5f) Color(0xFF263238) else Color.White
    Column(Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.fillMaxWidth().background(header).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Wifi, null, Modifier.size(20.dp), tint = foreground)
            Text("Hotspot", style = MaterialTheme.typography.titleMedium, color = foreground)
        }
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tile("$active", t("_hotspot_active", "Actifs"), Icons.Outlined.Laptop, Color(0xFF20A8D8), Modifier.weight(1f)) { navigate(Routes.ACTIVE) }
                Tile("$users", t("_users", "Utilisateurs"), Icons.Outlined.People, Color(0xFF4DBD74), Modifier.weight(1f)) { navigate(Routes.USERS) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tile(t("_add", "Ajouter"), t("_users", "Utilisateurs"), Icons.Outlined.People, Color(0xFFF8CB00), Modifier.weight(1f)) { navigate(Routes.USERS_ADD) }
                Tile(t("_generate", "Générer"), t("_vouchers", "Vouchers"), Icons.Outlined.ConfirmationNumber, Color(0xFFF86C6B), Modifier.weight(1f)) { navigate(Routes.VOUCHERS) }
            }
        }
    }
}

@Composable
private fun Tile(value: String, label: String, icon: ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.background(color).clickable(onClick = onClick).padding(10.dp)) {
        Text(value, color = Color.White, style = MaterialTheme.typography.titleLarge)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(icon, null, Modifier.size(16.dp), tint = Color.White)
            Text(label, color = Color.White, style = MaterialTheme.typography.bodySmall)
        }
    }
}

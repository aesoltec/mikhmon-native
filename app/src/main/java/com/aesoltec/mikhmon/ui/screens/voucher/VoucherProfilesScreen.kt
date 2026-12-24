package com.aesoltec.mikhmon.ui.screens.voucher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.components.ErrorBox
import com.aesoltec.mikhmon.ui.components.LoadingBox
import com.aesoltec.mikhmon.ui.components.MikhmonScreen
import com.aesoltec.mikhmon.ui.i18n.t

// Palette des classes bg-* de Mikhmon v7135.
private val voucherColors = listOf(
    Color(0xFF20A8D8), Color(0xFF6610F2), Color(0xFF6F42C1),
    Color(0xFFE83E8C), Color(0xFFF86C6B), Color(0xFFFFC107),
    Color(0xFF4DBD74), Color(0xFF20C997), Color(0xFF17A2B8),
    Color(0xFF73818F), Color(0xFF63C2DE),
)

@Composable
fun VoucherProfilesScreen(
    vm: AppViewModel,
    onOpenDrawer: () -> Unit,
    onOpen: (String) -> Unit,
    onGenerate: (String) -> Unit,
) {
    val voucherVm: VouchersViewModel = viewModel(factory = VouchersViewModel.factory(vm.session))
    val state by voucherVm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { voucherVm.loadOverview() }
    MikhmonScreen(
        title = t("_vouchers", "Bons"),
        onOpenDrawer = onOpenDrawer,
        actions = { IconButton(onClick = { voucherVm.loadOverview() }) { Icon(Icons.Outlined.Refresh, "Actualiser") } },
    ) { padding ->
        BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
            val columns = when {
                maxWidth >= 800.dp -> 3
                maxWidth >= 480.dp -> 2
                else -> 1
            }
            val profiles = listOf("all") + state.profiles
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.error?.let { ErrorBox(it) { voucherVm.loadOverview() } }
                if (state.loading) LoadingBox()
                if (!state.loading && state.error == null) {
                    profiles.chunked(columns).forEachIndexed { rowIndex, row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEachIndexed { columnIndex, profile ->
                                val index = rowIndex * columns + columnIndex
                                val count = if (profile == "all") state.totalUsers else state.userCounts[profile] ?: 0
                                Row(
                                    Modifier.weight(1f).heightIn(min = 88.dp)
                                        .background(voucherColors[index % voucherColors.size]).padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Outlined.ConfirmationNumber, null, Modifier.size(28.dp), tint = Color.White)
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("Profile : $profile", color = Color.White, style = MaterialTheme.typography.titleSmall)
                                        Text("$count ${if (count < 2) "Item" else "Items"}", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            TextButtonLink(t("_open", "Ouvrir")) { onOpen(profile) }
                                            TextButtonLink(t("_generate", "Générer")) { onGenerate(if (profile == "all") "" else profile) }
                                        }
                                    }
                                }
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TextButtonLink(label: String, onClick: () -> Unit) {
    androidx.compose.material3.TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
    ) { Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium) }
}

package com.aesoltec.mikhmon.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.i18n.t
import com.aesoltec.mikhmon.ui.theme.MikhmonTheme

/** Sélecteur rapide de langue et de thème, comme les menus de la barre Mikhmon. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickSettingsDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val language by vm.language.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("_settings", "Réglages")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t("_language", "Langue"), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    vm.lang.availableLanguages.forEach { lang ->
                        FilterChip(
                            selected = language == lang.code,
                            onClick = { vm.setLanguage(lang.code) },
                            label = { Text(lang.label) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(t("_theme", "Thème"), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MikhmonTheme.entries.forEach { item ->
                        FilterChip(
                            selected = theme == item.key,
                            onClick = { vm.setTheme(item.key) },
                            leadingIcon = {
                                Box(Modifier.size(12.dp).background(item.primary, CircleShape))
                            },
                            label = { Text(item.key.replaceFirstChar { it.uppercase() }) },
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(t("_close", "Fermer")) } },
    )
}

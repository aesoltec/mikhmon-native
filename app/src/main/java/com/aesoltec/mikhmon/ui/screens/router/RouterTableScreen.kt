package com.aesoltec.mikhmon.ui.screens.router

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aesoltec.mikhmon.domain.RouterSessionManager
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.components.ConfirmDialog
import com.aesoltec.mikhmon.ui.components.EmptyBox
import com.aesoltec.mikhmon.ui.components.ErrorBox
import com.aesoltec.mikhmon.ui.components.LoadingBox
import com.aesoltec.mikhmon.ui.components.MikhmonScreen
import com.aesoltec.mikhmon.ui.i18n.t

/** Action exécutable sur une ligne RouterOS (menu contextuel). */
data class RowAction(
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val confirmation: String? = null,
    val confirmationDetail: (Map<String, String>) -> String = { "" },
    val commands: (Map<String, String>) -> List<List<String>> = { emptyList() },
    /** Action multi-étapes nécessitant les réponses du routeur (nettoyages, résolutions d'id...). */
    val custom: (suspend (RouterSessionManager, Map<String, String>) -> Unit)? = null,
    val successMessage: String? = null,
)

/**
 * Écran générique de liste RouterOS: chargement, recherche locale, erreurs,
 * actions par ligne avec confirmation. Sert aux pages simples de Mikhmon.
 */
@Composable
fun RouterTableScreen(
    vm: AppViewModel,
    title: String,
    path: String,
    onOpenDrawer: () -> Unit,
    attributes: List<String> = emptyList(),
    searchFields: List<String> = listOf("name", "user", "address", "message", "comment", "mac-address", "uptime"),
    titleOf: (Map<String, String>) -> String = { row -> row["name"] ?: row["user"] ?: row["address"] ?: row["message"] ?: row[".id"] ?: "Élément" },
    subtitleOf: (Map<String, String>) -> String? = { row ->
        row.filterKeys { it != ".id" && it !in setOf("name", "user", "address", "message") }
            .entries.take(3).joinToString(" · ") { (k, v) -> "$k: $v" }.ifBlank { null }
    },
    actions: List<RowAction> = emptyList(),
    leadingContent: (@Composable () -> Unit)? = null,
) {
    val listVm: RouterListViewModel = viewModel(factory = RouterListViewModel.factory(vm.session))
    val state by listVm.state.collectAsStateWithLifecycle()
    var search by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<Pair<Map<String, String>, RowAction>?>(null) }
    var expandedRow by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(path, attributes) { listVm.load(path, attributes) }

    val filtered = remember(state.rows, search) {
        if (search.isBlank()) state.rows
        else state.rows.filter { row ->
            searchFields.any { field -> row[field]?.contains(search, ignoreCase = true) == true }
        }
    }

    MikhmonScreen(
        title = title,
        onOpenDrawer = onOpenDrawer,
        actions = {
            IconButton(onClick = { listVm.reload() }) {
                Icon(Icons.Outlined.Search, "Actualiser")
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 12.dp)) {
            leadingContent?.invoke()
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(t("_search", "Rechercher…")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            )
            state.error?.let { ErrorBox(it) { listVm.reload() } }
            state.message?.let {
                Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }
            if (state.loading && state.rows.isEmpty()) {
                LoadingBox()
            } else if (filtered.isEmpty()) {
                EmptyBox(t("_no_data", "Aucune donnée"))
            } else {
                Text(
                    "${filtered.size} ${t("_items", "élément(s)")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline,
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
                    items(filtered, key = { it[".id"] ?: it.hashCode().toString() }) { row ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        titleOf(row),
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    subtitleOf(row)?.let {
                                        Text(
                                            it,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.outline,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (actions.isNotEmpty()) {
                                    Box {
                                        IconButton(onClick = { expandedRow = row[".id"] ?: row.hashCode().toString() }) {
                                            Icon(Icons.Outlined.MoreVert, "Actions")
                                        }
                                        DropdownMenu(
                                            expanded = expandedRow == (row[".id"] ?: row.hashCode().toString()),
                                            onDismissRequest = { expandedRow = null },
                                        ) {
                                            actions.forEach { action ->
                                                DropdownMenuItem(
                                                    text = { Text(action.label) },
                                                    leadingIcon = { Icon(action.icon, null, Modifier.size(18.dp)) },
                                                    onClick = {
                                                        expandedRow = null
                                                        val custom = action.custom
                                                        when {
                                                            action.confirmation != null -> pending = row to action
                                                            custom != null -> listVm.runCustom(action.successMessage) { activeSession -> custom(activeSession, row) }
                                                            else -> listVm.executeSequence(action.commands(row), action.successMessage)
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pending?.let { (row, action) ->
        ConfirmDialog(
            title = action.confirmation ?: "",
            message = action.confirmationDetail(row),
            confirmLabel = action.label,
            destructive = action.destructive,
            onConfirm = {
                pending = null
                val custom = action.custom
                if (custom != null) listVm.runCustom(action.successMessage) { activeSession -> custom(activeSession, row) }
                else listVm.executeSequence(action.commands(row), action.successMessage)
            },
            onDismiss = { pending = null },
        )
    }
}

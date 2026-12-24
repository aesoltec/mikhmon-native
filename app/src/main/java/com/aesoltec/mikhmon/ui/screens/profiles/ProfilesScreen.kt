package com.aesoltec.mikhmon.ui.screens.profiles

import com.aesoltec.mikhmon.core.scripts.ScriptVersion

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.components.ConfirmDialog
import com.aesoltec.mikhmon.ui.components.EmptyBox
import com.aesoltec.mikhmon.ui.components.ErrorBox
import com.aesoltec.mikhmon.ui.components.LoadingBox
import com.aesoltec.mikhmon.ui.components.MikhmonScreen
import com.aesoltec.mikhmon.ui.components.SimpleDropdown
import com.aesoltec.mikhmon.ui.components.VerticalSpacer
import com.aesoltec.mikhmon.ui.i18n.t

private val expiryModes = listOf(
    "0" to "Aucun",
    "rem" to "Remove",
    "ntf" to "Notice",
    "remc" to "Remove & Record",
    "ntfc" to "Notice & Record",
)

private fun expiryLabel(mode: String): String = expiryModes.firstOrNull { it.first == mode }?.second ?: "Aucun"

private fun expiryLabelFromScript(onLogin: String): String = when {
    onLogin.contains(",remc,") -> "Remove & Record"
    onLogin.contains(",ntfc,") -> "Notice & Record"
    onLogin.contains(",rem,") -> "Remove"
    onLogin.contains(",ntf,") -> "Notice"
    else -> "Aucun"
}

/** Profils utilisateurs Hotspot: liste, création/édition avec script d'expiration, suppression. */
@Composable
fun ProfilesScreen(vm: AppViewModel, onOpenDrawer: () -> Unit, startAdd: Boolean = false) {
    val profilesVm: HotspotProfilesViewModel = viewModel(factory = HotspotProfilesViewModel.factory(vm.session))
    val state by profilesVm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        profilesVm.load()
        if (startAdd) profilesVm.openAdd()
    }

    val draft = state.draft
    if (draft == null) {
        ProfileList(state, profilesVm, onOpenDrawer)
    } else {
        ProfileForm(state, draft, profilesVm)
    }
}

@Composable
private fun ProfileList(
    state: HotspotProfilesViewModel.UiState,
    profilesVm: HotspotProfilesViewModel,
    onOpenDrawer: () -> Unit,
) {
    var deleteTarget by remember { mutableStateOf<Map<String, String>?>(null) }
    MikhmonScreen(
        title = t("_user_profile", "Profils utilisateurs"),
        onOpenDrawer = onOpenDrawer,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { profilesVm.openAdd() },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text(t("_add_user_profile", "Ajouter un profil")) },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 12.dp)) {
            state.error?.let { ErrorBox(it) { profilesVm.load() } }
            state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
            if (state.loading && state.profiles.isEmpty()) LoadingBox()
            else if (state.profiles.isEmpty()) EmptyBox(t("_no_data", "Aucun profil"), Icons.Outlined.PieChart)
            else LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
                items(state.profiles, key = { it[".id"] ?: it.hashCode().toString() }) { row ->
                    val onLogin = row["on-login"].orEmpty()
                    Card(onClick = { profilesVm.openEdit(row) }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(row["name"].orEmpty(), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    listOfNotNull(
                                        "Partagé: ${row["shared-users"].orEmpty().ifBlank { "1" }}",
                                        row["rate-limit"]?.takeIf { it.isNotBlank() }?.let { "Débit: $it" },
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                                Text(
                                    listOfNotNull(
                                        "Expiration: ${expiryLabelFromScript(onLogin)}",
                                        onLogin.split(",").getOrNull(3)?.takeIf { it.isNotBlank() }?.let { "Validité: $it" },
                                        onLogin.split(",").getOrNull(2)?.takeIf { it.isNotBlank() && it != "0" }?.let { "Prix: $it" },
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { deleteTarget = row }) {
                                Icon(Icons.Outlined.Delete, "Supprimer", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
    deleteTarget?.let { target ->
        ConfirmDialog(
            title = t("_delete_profile", "Supprimer ce profil ?"),
            message = target["name"].orEmpty(),
            confirmLabel = t("_delete", "Supprimer"),
            destructive = true,
            onConfirm = { profilesVm.remove(target); deleteTarget = null },
            onDismiss = { deleteTarget = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileForm(
    state: HotspotProfilesViewModel.UiState,
    draft: ProfileDraft,
    profilesVm: HotspotProfilesViewModel,
) {
    var name by remember(draft) { mutableStateOf(draft.name) }
    var addressPool by remember(draft) { mutableStateOf(draft.addressPool) }
    var sharedUsers by remember(draft) { mutableStateOf(draft.sharedUsers) }
    var rateLimit by remember(draft) { mutableStateOf(draft.rateLimit) }
    var scriptVersion by remember(draft) { mutableStateOf(draft.scriptVersion) }
    var expMode by remember(draft) { mutableStateOf(draft.expMode) }
    var validity by remember(draft) { mutableStateOf(draft.validity) }
    var price by remember(draft) { mutableStateOf(draft.price) }
    var sellingPrice by remember(draft) { mutableStateOf(draft.sellingPrice) }
    var lockUser by remember(draft) { mutableStateOf(draft.lockUser) }
    var parentQueue by remember(draft) { mutableStateOf(draft.parentQueue) }
    var confirmScript by remember(draft) { mutableStateOf(false) }

    fun saveProfile() {
        profilesVm.save(draft.copy(
            name = name, addressPool = addressPool, sharedUsers = sharedUsers,
            rateLimit = rateLimit, expMode = expMode, validity = validity,
            price = price, sellingPrice = sellingPrice, lockUser = lockUser,
            parentQueue = parentQueue, scriptVersion = scriptVersion,
        ))
    }

    if (confirmScript) {
        ConfirmDialog(
            title = "Remplacer le script de connexion ?",
            message = "L'enregistrement régénère on-login et le scheduler du profil selon la version sélectionnée. Un script personnalisé sera remplacé.",
            confirmLabel = t("_save", "Enregistrer"),
            onConfirm = { confirmScript = false; saveProfile() },
            onDismiss = { confirmScript = false },
        )
    }

    MikhmonScreen(title = if (draft.isEdit) t("_edit", "Modifier") + " ${draft.name}" else t("_add_user_profile", "Ajouter un profil"), onOpenDrawer = { profilesVm.closeDraft() }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(name, { name = it }, label = { Text(t("_name", "Nom")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            SimpleDropdown("Address Pool", addressPool, listOf("none") + state.pools, { addressPool = it }, Modifier.fillMaxWidth())
            OutlinedTextField(sharedUsers, { sharedUsers = it }, label = { Text("Shared Users") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(rateLimit, { rateLimit = it }, label = { Text("Rate limit [up/down]") }, placeholder = { Text("512k/1M") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Version des scripts Mikhmon", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ScriptVersion.entries.forEach { version ->
                    FilterChip(selected = scriptVersion == version, onClick = { scriptVersion = version }, label = { Text(version.label) })
                }
            }
            Text(t("_expired_mode", "Mode d'expiration"), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                expiryModes.forEach { (key, label) ->
                    FilterChip(selected = expMode == key, onClick = { expMode = key }, label = { Text(label) })
                }
            }
            if (expMode != "0") {
                OutlinedTextField(
                    validity, { validity = it }, label = { Text(t("_validity", "Validité")) },
                    supportingText = { Text("ex. 1d, 12h (durée avant expiration)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    price, { price = it.filter(Char::isDigit) }, label = { Text(t("_price", "Prix")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    sellingPrice, { sellingPrice = it.filter(Char::isDigit) }, label = { Text(t("_selling_price", "Prix de vente")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(lockUser, { lockUser = it })
                Text(" ${t("_lock_user", "Verrouiller l'utilisateur (MAC)")}", style = MaterialTheme.typography.bodyMedium)
            }
            SimpleDropdown("Parent Queue", parentQueue, listOf("none") + state.queues, { parentQueue = it }, Modifier.fillMaxWidth())
            state.error?.let { ErrorBox(it) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !state.saving && name.isNotBlank() && (expMode == "0" || validity.isNotBlank()),
                    onClick = { if (draft.isEdit && draft.onLogin.isNotBlank()) confirmScript = true else saveProfile() },
                ) { Text(if (state.saving) "…" else t("_save", "Enregistrer")) }
                OutlinedButton(onClick = { profilesVm.closeDraft() }) { Text(t("_cancel", "Annuler")) }
            }
        }
    }
}

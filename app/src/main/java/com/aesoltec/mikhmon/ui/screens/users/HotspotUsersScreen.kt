package com.aesoltec.mikhmon.ui.screens.users

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aesoltec.mikhmon.core.util.RouterOsFormat
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.components.ConfirmDialog
import com.aesoltec.mikhmon.ui.components.EmptyBox
import com.aesoltec.mikhmon.ui.components.ErrorBox
import com.aesoltec.mikhmon.ui.components.LoadingBox
import com.aesoltec.mikhmon.ui.components.MikhmonScreen
import com.aesoltec.mikhmon.ui.components.SearchField
import com.aesoltec.mikhmon.ui.components.SimpleDropdown
import com.aesoltec.mikhmon.ui.components.VerticalSpacer
import com.aesoltec.mikhmon.ui.i18n.t
import android.content.Intent

/** Utilisateurs Hotspot : liste filtrable, création/édition, activer, supprimer, réinitialiser. */
@Composable
fun HotspotUsersScreen(vm: AppViewModel, onOpenDrawer: () -> Unit, startAdd: Boolean = false, initialProfile: String? = null) {
    val usersVm: HotspotUsersViewModel = viewModel(factory = HotspotUsersViewModel.factory(vm.session))
    val state by usersVm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        if (initialProfile != null) usersVm.setProfileFilter(initialProfile) else usersVm.load()
        if (startAdd) usersVm.openAdd()
    }

    val draft = state.draft
    if (draft == null) {
        UsersList(vm, state, usersVm, onOpenDrawer)
    } else {
        UserForm(state, draft, usersVm, onBack = { usersVm.closeDraft() })
    }
}

@Composable
private fun UsersList(
    vm: AppViewModel,
    state: HotspotUsersViewModel.UiState,
    usersVm: HotspotUsersViewModel,
    onOpenDrawer: () -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var pendingRemove by remember { mutableStateOf<Map<String, String>?>(null) }
    var pendingRemoveComment by remember { mutableStateOf<String?>(null) }
    var confirmExpired by remember { mutableStateOf(false) }
    val context = LocalContext.current

    fun exportUsers(mode: String) {
        val text = if (mode == "csv") {
            buildString {
                appendLine("Username,Password,Profile,Time Limit,Data Limit,Comment")
                state.users.forEach { user ->
                    appendLine(
                        listOf("name", "password", "profile", "limit-uptime", "limit-bytes-total", "comment")
                            .joinToString(",") { key -> "\"${user[key].orEmpty().replace("\"", "\"\"")}\"" }
                    )
                }
            }
        } else {
            buildString {
                appendLine("/ip hotspot user")
                state.users.forEach { user ->
                    appendLine(
                        "add name=\"${user["name"].orEmpty()}\" password=\"${user["password"].orEmpty()}\" " +
                            "profile=\"${user["profile"].orEmpty()}\" comment=\"${user["comment"].orEmpty()}\" " +
                            "limit-uptime=\"${user["limit-uptime"].orEmpty()}\" limit-bytes-total=\"${user["limit-bytes-total"].orEmpty()}\""
                    )
                }
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "mikhmon-users-$mode")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Export utilisateurs"))
    }

    val filtered = remember(state.users, search) {
        if (search.isBlank()) state.users
        else state.users.filter { row ->
            listOf("name", "comment", "profile", "mac-address", "server").any {
                row[it]?.contains(search, ignoreCase = true) == true
            }
        }
    }

    MikhmonScreen(
        title = t("_users", "Utilisateurs"),
        onOpenDrawer = onOpenDrawer,
        actions = { IconButton(onClick = { usersVm.load() }) { Icon(Icons.Outlined.Refresh, "Actualiser") } },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 12.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                var menuOpen by remember { mutableStateOf(false) }
                val compact = maxWidth < 420.dp
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(onClick = { usersVm.openAdd() }) {
                        Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                        Text(" ${t("_add_user", "Ajouter un utilisateur")}", maxLines = 1)
                    }
                    if (!compact) {
                        TextButton(enabled = state.users.isNotEmpty(), onClick = { exportUsers("script") }) { Text("Script") }
                        TextButton(enabled = state.users.isNotEmpty(), onClick = { exportUsers("csv") }) { Text("CSV") }
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Outlined.MoreVert, "Autres actions") }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (compact) {
                                DropdownMenuItem(text = { Text("Script") }, enabled = state.users.isNotEmpty(), onClick = { menuOpen = false; exportUsers("script") })
                                DropdownMenuItem(text = { Text("CSV") }, enabled = state.users.isNotEmpty(), onClick = { menuOpen = false; exportUsers("csv") })
                            }
                            DropdownMenuItem(
                                text = { Text(if (state.expiredOnly) t("_show_all", "Tout afficher") else t("_expired", "Expir�s")) },
                                onClick = { menuOpen = false; usersVm.setExpiredOnly(!state.expiredOnly) },
                            )
                        }
                    }
                }
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = state.filterProfile == "all" && state.filterComment == null && !state.expiredOnly,
                    onClick = { usersVm.setProfileFilter("all") },
                    label = { Text(t("_show_all", "Tout")) },
                )
                state.profiles.forEach { profile ->
                    FilterChip(
                        selected = state.filterProfile == profile,
                        onClick = { usersVm.setProfileFilter(profile) },
                        label = { Text(profile) },
                    )
                }
            }
            SearchField(search, { search = it }, t("_search", "Rechercher…"))
            VerticalSpacer(4)
            state.error?.let { ErrorBox(it) { usersVm.load() } }
            state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
            if (state.expiredOnly) {
                OutlinedButton(onClick = { confirmExpired = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Delete, null, Modifier.size(18.dp))
                    Text(" ${t("_remove_expired", "Supprimer les utilisateurs expirés")} (${state.users.size})")
                }
            }
            if (state.filterComment != null) {
                OutlinedButton(onClick = { pendingRemoveComment = state.filterComment }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Delete, null, Modifier.size(18.dp))
                    Text(" ${t("_by_comment", "Supprimer par commentaire")} : ${state.filterComment}")
                }
            }
            if (state.loading && state.users.isEmpty()) LoadingBox()
            else if (filtered.isEmpty()) EmptyBox(t("_no_data", "Aucune donnée"))
            else {
                Text(
                    "${filtered.size} ${t("_items", "élément(s)")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline,
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
                    items(filtered, key = { it[".id"] ?: it.hashCode().toString() }) { user ->
                        UserCard(
                            user = user,
                            onEdit = { usersVm.openEdit(user) },
                            onToggle = { usersVm.toggleEnabled(user) },
                            onRemove = { pendingRemove = user },
                        )
                    }
                }
            }
        }
    }

    pendingRemove?.let { user ->
        ConfirmDialog(
            title = t("_delete_user", "Supprimer cet utilisateur ?"),
            message = user["name"].orEmpty(),
            confirmLabel = t("_delete", "Supprimer"),
            destructive = true,
            onConfirm = { usersVm.remove(user); pendingRemove = null },
            onDismiss = { pendingRemove = null },
        )
    }
    pendingRemoveComment?.let { comment ->
        ConfirmDialog(
            title = t("_by_comment", "Supprimer par commentaire"),
            message = "$comment : tous les utilisateurs inutilisés de ce lot seront supprimés.",
            confirmLabel = t("_delete", "Supprimer"),
            destructive = true,
            onConfirm = { usersVm.removeByComment(comment); pendingRemoveComment = null },
            onDismiss = { pendingRemoveComment = null },
        )
    }
    if (confirmExpired) {
        ConfirmDialog(
            title = t("_remove_expired", "Supprimer les utilisateurs expirés"),
            message = "${state.users.size} utilisateur(s) expiré(s).",
            confirmLabel = t("_delete", "Supprimer"),
            destructive = true,
            onConfirm = { usersVm.removeExpired(); confirmExpired = false },
            onDismiss = { confirmExpired = false },
        )
    }
}

@Composable
private fun UserCard(
    user: Map<String, String>,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onRemove: () -> Unit,
) {
    val disabled = user["disabled"] == "true"
    val expired = user["limit-uptime"] == "1s"
    Card(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(user["name"].orEmpty(), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(
                            user["profile"]?.takeIf { it.isNotBlank() },
                            user["server"]?.takeIf { it.isNotBlank() && it != "all" },
                        ).joinToString(" · ").ifBlank { "-" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                if (expired) Text("expiré", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                IconButton(onClick = onToggle) {
                    Icon(
                        if (disabled) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                        if (disabled) "Activer" else "Désactiver",
                        tint = if (disabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onRemove) { Icon(Icons.Outlined.Delete, "Supprimer", tint = MaterialTheme.colorScheme.error) }
            }
            val uptime = RouterOsFormat.humanDuration(user["uptime"]?.ifBlank { "0" } ?: "0", keepSeconds = true)
            if (uptime.isNotBlank()) {
                Text("Uptime: $uptime", style = MaterialTheme.typography.bodySmall)
            }
            val bytesIn = RouterOsFormat.formatBytes(user["bytes-in"])
            val bytesOut = RouterOsFormat.formatBytes(user["bytes-out"])
            if (bytesIn != "0 B" || bytesOut != "0 B") {
                Text("In: $bytesIn · Out: $bytesOut", style = MaterialTheme.typography.bodySmall)
            }
            user["comment"]?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun UserForm(
    state: HotspotUsersViewModel.UiState,
    draft: UserDraft,
    usersVm: HotspotUsersViewModel,
    onBack: () -> Unit,
) {
    var name by remember(draft) { mutableStateOf(draft.name) }
    var password by remember(draft) { mutableStateOf(draft.password) }
    var showPassword by remember { mutableStateOf(false) }
    var profile by remember(draft) { mutableStateOf(draft.profile) }
    var server by remember(draft) { mutableStateOf(draft.server) }
    var timeLimit by remember(draft) { mutableStateOf(draft.timeLimit) }
    var dataLimit by remember(draft) { mutableStateOf(draft.dataLimit) }
    var dataUnit by remember(draft) { mutableStateOf(draft.dataUnit) }
    var comment by remember(draft) { mutableStateOf(draft.comment) }
    var disabled by remember(draft) { mutableStateOf(draft.disabled) }
    var confirmRemove by remember { mutableStateOf(false) }

    val isEdit = draft.id != null
    val profileOptions = remember(state.profiles, draft.profile) {
        if (draft.profile.isNotBlank() && draft.profile !in state.profiles) state.profiles + draft.profile else state.profiles
    }
    LaunchedEffect(profileOptions) {
        if (profile.isBlank()) profile = profileOptions.firstOrNull().orEmpty()
    }
    val serverOptions = remember(state.servers, draft.server) {
        (listOf("all") + state.servers).distinct().let { if (draft.server !in it) it + draft.server else it }
    }

    MikhmonScreen(
        title = if (isEdit) t("_edit_user", "Modifier l'utilisateur") else t("_add_user", "Ajouter un utilisateur"),
        onOpenDrawer = onBack,
        actions = {},
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(name, { name = it }, label = { Text(t("_name", "Nom")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                password, { password = it },
                label = { Text(t("_password", "Mot de passe")) }, singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, "Afficher")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            SimpleDropdown(t("_server", "Serveur"), server, serverOptions, { server = it }, Modifier.fillMaxWidth())
            SimpleDropdown(t("_profile", "Profil"), profile.ifBlank { profileOptions.firstOrNull().orEmpty() }, profileOptions, { profile = it }, Modifier.fillMaxWidth())
            if (isEdit) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(disabled, { disabled = it })
                    Text(" ${t("_enabled", "Activé")}", style = MaterialTheme.typography.bodyMedium)
                }
                if (draft.uptime.isNotBlank()) {
                    Text(
                        "Uptime: ${RouterOsFormat.humanDuration(draft.uptime)} · In: ${RouterOsFormat.formatBytes(draft.bytesIn)} / Out: ${RouterOsFormat.formatBytes(draft.bytesOut)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (draft.mac.isNotBlank()) Text("MAC: ${draft.mac}", style = MaterialTheme.typography.bodySmall)
            }
            OutlinedTextField(
                timeLimit, { timeLimit = it },
                label = { Text(t("_time_limit", "Limite de temps")) },
                supportingText = { Text("ex. 1d, 6h, 30m (vide = illimité)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    dataLimit, { dataLimit = it.filter(Char::isDigit) },
                    label = { Text(t("_data_limit", "Limite de données")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.weight(1f),
                )
                SimpleDropdown(
                    "",
                    if (dataUnit == UserDraft.GB) "GB" else "MB",
                    listOf("MB", "GB"),
                    { dataUnit = if (it == "GB") UserDraft.GB else UserDraft.MB },
                    Modifier.weight(0.5f),
                )
            }
            OutlinedTextField(
                comment, { comment = it },
                label = { Text(t("_comment", "Commentaire")) },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            state.error?.let { ErrorBox(it) }
            HorizontalDivider()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !state.saving && name.isNotBlank(),
                    onClick = {
                        usersVm.save(
                            draft.copy(
                                name = name, password = password, profile = profile, server = server,
                                timeLimit = timeLimit, dataLimit = dataLimit, dataUnit = dataUnit,
                                comment = comment, disabled = disabled,
                            )
                        )
                    },
                ) { Text(if (state.saving) "…" else t("_save", "Enregistrer")) }
                OutlinedButton(onClick = onBack) { Text(t("_cancel", "Annuler")) }
            }
            if (isEdit) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { confirmRemove = true }) {
                        Icon(Icons.Outlined.Delete, null, Modifier.size(18.dp))
                        Text(" ${t("_remove", "Supprimer")}")
                    }
                    if (draft.timeLimit.isBlank() && draft.rawComment.isNotBlank()) {
                        OutlinedButton(onClick = { usersVm.reset(draftToRow(draft)) }) {
                            Icon(Icons.Outlined.RestartAlt, null, Modifier.size(18.dp))
                            Text(" Reset")
                        }
                    }
                }
            }
        }
    }
    if (confirmRemove) {
        ConfirmDialog(
            title = t("_delete_user", "Supprimer cet utilisateur ?"),
            message = draft.name,
            confirmLabel = t("_delete", "Supprimer"),
            destructive = true,
            onConfirm = { confirmRemove = false; usersVm.remove(draftToRow(draft)); onBack() },
            onDismiss = { confirmRemove = false },
        )
    }
}

private fun draftToRow(draft: UserDraft): Map<String, String> = buildMap {
    draft.id?.let { put(".id", it) }
    put("name", draft.name)
    put("comment", draft.rawComment)
}

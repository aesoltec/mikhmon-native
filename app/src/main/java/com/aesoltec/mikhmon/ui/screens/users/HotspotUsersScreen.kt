package com.aesoltec.mikhmon.ui.screens.users

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import com.aesoltec.mikhmon.core.print.printVouchers
import com.aesoltec.mikhmon.data.model.VoucherData
import com.aesoltec.mikhmon.data.model.VoucherTemplateKind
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
fun HotspotUsersScreen(vm: AppViewModel, onOpenDrawer: () -> Unit, startAdd: Boolean = false, initialProfile: String? = null, onGenerate: (String) -> Unit = {}) {
    val usersVm: HotspotUsersViewModel = viewModel(factory = HotspotUsersViewModel.factory(vm.session))
    val state by usersVm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        if (initialProfile != null) usersVm.setProfileFilter(initialProfile)
        usersVm.load()
        if (startAdd) usersVm.openAdd()
    }

    val draft = state.draft
    if (draft == null) {
        UsersList(vm, state, usersVm, onOpenDrawer, onGenerate)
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
    onGenerate: (String) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var pendingRemove by remember { mutableStateOf<Map<String, String>?>(null) }
    var pendingRemoveComment by remember { mutableStateOf<String?>(null) }
    var confirmExpired by remember { mutableStateOf(false) }
    var grouping by remember { mutableStateOf(UserGrouping.NONE) }
    var sort by remember { mutableStateOf(UserSort.NAME) }
    var ascending by remember { mutableStateOf(true) }
    var sortMenu by remember { mutableStateOf(false) }
    var commentPicker by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val routerLogo = remember(vm.activeProfile?.id) { vm.activeProfile?.id?.let { vm.logos.load(it) } }
    val filtered = remember(state.users, state.filterProfile, state.filterComment, state.expiredOnly, search) {
        filterHotspotUsers(state.users, state.filterProfile, state.filterComment, state.expiredOnly, search)
    }
    val sorted = remember(filtered, sort, ascending) {
        val comparator = Comparator<Map<String, String>> { a, b ->
            if (sort == UserSort.IN || sort == UserSort.OUT) {
                (a[sort.key]?.toLongOrNull() ?: 0L).compareTo(b[sort.key]?.toLongOrNull() ?: 0L)
            } else if (sort == UserSort.UPTIME) {
                (RouterOsFormat.parseDuration(a[sort.key]) ?: 0L).compareTo(RouterOsFormat.parseDuration(b[sort.key]) ?: 0L)
            } else a[sort.key].orEmpty().compareTo(b[sort.key].orEmpty(), ignoreCase = true)
        }
        filtered.sortedWith(if (ascending) comparator else comparator.reversed())
    }
    val groups = remember(sorted, grouping) {
        when (grouping) {
            UserGrouping.NONE -> listOf("" to sorted)
            UserGrouping.PROFILE -> sorted.groupBy { it["profile"].orEmpty() }.toSortedMap().toList()
            UserGrouping.COMMENT -> sorted.groupBy { it["comment"].orEmpty() }.toSortedMap().toList()
        }
    }

    fun printUsers(users: List<Map<String, String>>, kind: VoucherTemplateKind, qr: Boolean) {
        val currency = vm.activeProfile?.currency.orEmpty()
        val vouchers = users.mapIndexed { index, user ->
            val profile = user["profile"].orEmpty()
            val parts = state.profileDetails[profile]?.get("on-login").orEmpty().split(",")
            val price = parts.getOrNull(4)?.takeIf { it.isNotBlank() && it != "0" }
                ?: parts.getOrNull(2)?.takeIf { it.isNotBlank() && it != "0" }.orEmpty()
            val bytes = user["limit-bytes-total"]?.toLongOrNull() ?: 0L
            VoucherData(
                hotspotName = vm.activeProfile?.hotspotName.orEmpty(),
                username = user["name"].orEmpty(), password = user["password"].orEmpty(),
                profile = profile, timeLimit = user["limit-uptime"].orEmpty(),
                dataLimit = if (bytes > 0) RouterOsFormat.formatBytes(bytes) else "",
                price = if (price.isBlank()) "" else "$currency $price",
                validity = parts.getOrNull(3).orEmpty(), comment = user["comment"].orEmpty(),
                dnsName = vm.activeProfile?.dnsName.orEmpty(), number = index + 1, qrRequested = qr,
            )
        }
        printVouchers(context, vouchers, kind, vm.voucherTemplates.load(kind), routerLogo)
    }

    fun exportUsers(mode: String) {
        val text = if (mode == "csv") {
            buildString {
                appendLine("Username,Password,Profile,Time Limit,Data Limit,Comment")
                filtered.forEach { user ->
                    appendLine(
                        listOf("name", "password", "profile", "limit-uptime", "limit-bytes-total", "comment")
                            .joinToString(",") { key -> "\"${user[key].orEmpty().replace("\"", "\"\"")}\"" }
                    )
                }
            }
        } else {
            buildString {
                appendLine("/ip hotspot user")
                filtered.forEach { user ->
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
                            DropdownMenuItem(text = { Text(t("_generate", "Générer")) }, onClick = {
                                menuOpen = false; onGenerate(state.filterProfile.takeUnless { it == "all" }.orEmpty())
                            })
                            DropdownMenuItem(
                                text = { Text(if (state.expiredOnly) t("_show_all", "Tout afficher") else t("_expired", "Expirés")) },
                                onClick = { menuOpen = false; usersVm.setExpiredOnly(!state.expiredOnly) },
                            )
                        }
                    }
                }
            }
            SearchField(search, { search = it }, t("_search", "Rechercher…"))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    var profilesOpen by remember { mutableStateOf(false) }
                    OutlinedButton(onClick = { profilesOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (state.filterProfile == "all") "Profil" else state.filterProfile,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(expanded = profilesOpen, onDismissRequest = { profilesOpen = false }) {
                        (listOf("all") + state.profiles.filter { it != "all" }).forEach { profile ->
                            DropdownMenuItem(
                                text = { Text(if (profile == "all") "Tous les profils" else profile) },
                                onClick = { usersVm.setProfileFilter(profile); profilesOpen = false },
                            )
                        }
                    }
                }
                OutlinedButton(onClick = { commentPicker = true }, modifier = Modifier.weight(1f)) {
                    Text(state.filterComment?.ifBlank { "Sans commentaire" } ?: "Commentaire",
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(onClick = { printUsers(sorted, VoucherTemplateKind.DEFAULT, false) }, enabled = sorted.isNotEmpty()) { Text("Par défaut") }
                Button(onClick = { printUsers(sorted, VoucherTemplateKind.DEFAULT, true) }, enabled = sorted.isNotEmpty()) { Text("QR") }
                Button(onClick = { printUsers(sorted, VoucherTemplateKind.SMALL, true) }, enabled = sorted.isNotEmpty()) { Text("Petit") }
                Box {
                    OutlinedButton(onClick = { sortMenu = true }) { Text("Tri : ${sort.label}") }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        DropdownMenuItem(text = { Text(if (ascending) "Ordre décroissant" else "Ordre croissant") }, onClick = {
                            ascending = !ascending; sortMenu = false
                        })
                        UserSort.entries.forEach { option ->
                            DropdownMenuItem(text = { Text(option.label) }, onClick = { sort = option; sortMenu = false })
                        }
                    }
                }
            }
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
                    groups.forEach { (group, users) ->
                        if (grouping != UserGrouping.NONE) {
                            item(key = "group:$group") {
                                Text(
                                    "${group.ifBlank { "Sans valeur" }} · ${users.size}",
                                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        items(users, key = { "user:${it[".id"] ?: it.hashCode()}" }) { user ->
                            UserCard(
                                user = user,
                                onEdit = { usersVm.openEdit(user) },
                                onToggle = { usersVm.toggleEnabled(user) },
                                onRemove = { pendingRemove = user },
                                onPrint = { kind, qr -> printUsers(listOf(user), kind, qr) },
                                onComment = { usersVm.setCommentFilter(it) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (commentPicker) {
        val comments = state.users
            .filter { state.filterProfile == "all" || it["profile"] == state.filterProfile }
            .groupingBy { it["comment"].orEmpty() }.eachCount()
        CommentPicker(comments, onSelect = { usersVm.setCommentFilter(it); commentPicker = false }, onDismiss = { commentPicker = false })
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

private enum class UserSort(val label: String, val key: String) {
    NAME("Nom", "name"), SERVER("Serveur", "server"), PROFILE("Profil", "profile"),
    MAC("MAC", "mac-address"), UPTIME("Temps", "uptime"), IN("Bytes In", "bytes-in"),
    OUT("Bytes Out", "bytes-out"), COMMENT("Commentaire", "comment"),
}

internal enum class UserGrouping(val label: String) {
    NONE("Sans groupe"), PROFILE("Par profil"), COMMENT("Par commentaire"),
}

/** Filters can be combined. The full inventory remains available to the selectors. */
internal fun filterHotspotUsers(
    users: List<Map<String, String>>, profile: String, comment: String?, expired: Boolean, search: String,
): List<Map<String, String>> {
    val query = search.trim()
    return users.filter { user ->
        (profile == "all" || user["profile"] == profile) &&
            (comment == null || user["comment"].orEmpty() == comment) &&
            (!expired || user["limit-uptime"] == "1s") &&
            (query.isEmpty() || listOf("name", "profile", "comment", "mac-address", "server").any {
                user[it]?.contains(query, ignoreCase = true) == true
            })
    }
}

@Composable
private fun CommentPicker(counts: Map<String, Int>, onSelect: (String?) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filtrer par commentaire") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchField(query, { query = it })
                TextButton(onClick = { onSelect(null) }) { Text("Tous les commentaires") }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                    items(counts.entries.sortedBy { it.key }.filter { it.key.contains(query, ignoreCase = true) }) { entry ->
                        TextButton(onClick = { onSelect(entry.key) }, modifier = Modifier.fillMaxWidth()) {
                            Text("${entry.key.ifBlank { "Sans commentaire" }} [${entry.value}]", maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fermer") } },
    )
}

@Composable
private fun UserCard(
    user: Map<String, String>,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onRemove: () -> Unit,
    onPrint: (VoucherTemplateKind, Boolean) -> Unit,
    onComment: (String) -> Unit,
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
                Box {
                    var printMenu by remember { mutableStateOf(false) }
                    IconButton(onClick = { printMenu = true }) { Icon(Icons.Outlined.Print, "Imprimer") }
                    DropdownMenu(expanded = printMenu, onDismissRequest = { printMenu = false }) {
                        listOf(
                            Triple("Standard", VoucherTemplateKind.DEFAULT, false),
                            Triple("QR", VoucherTemplateKind.DEFAULT, true),
                            Triple("Petit", VoucherTemplateKind.SMALL, true),
                        ).forEach { (label, kind, qr) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { printMenu = false; onPrint(kind, qr) })
                        }
                    }
                }
                IconButton(onClick = onRemove) { Icon(Icons.Outlined.Delete, "Supprimer", tint = MaterialTheme.colorScheme.error) }
            }
            user["mac-address"]?.takeIf { it.isNotBlank() }?.let { Text("MAC : $it", style = MaterialTheme.typography.bodySmall) }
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
                Text(it, Modifier.clickable { onComment(it) }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    var passwordChanged by remember(draft) { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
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
                password, { password = it; passwordChanged = true },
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
                    dataLimit, { if (it.matches(Regex("[0-9]*\\.?[0-9]*"))) dataLimit = it },
                    label = { Text(t("_data_limit", "Limite de données")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                                comment = comment, disabled = disabled, passwordChanged = passwordChanged,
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
                        OutlinedButton(onClick = { confirmReset = true }) {
                            Icon(Icons.Outlined.RestartAlt, null, Modifier.size(18.dp))
                            Text(" Reset")
                        }
                    }
                }
            }
        }
    }
    if (confirmReset) {
        ConfirmDialog(
            title = "Réinitialiser cet utilisateur ?",
            message = "Les compteurs, le commentaire et le scheduler associé seront réinitialisés.",
            confirmLabel = "Réinitialiser",
            destructive = true,
            onConfirm = { confirmReset = false; usersVm.reset(draftToRow(draft)) },
            onDismiss = { confirmReset = false },
        )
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

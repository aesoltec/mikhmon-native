package com.aesoltec.mikhmon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aesoltec.mikhmon.core.discovery.DiscoveredRouter
import com.aesoltec.mikhmon.domain.RouterSessionState
import com.aesoltec.mikhmon.ui.AppViewModel
import com.aesoltec.mikhmon.ui.MainShell
import com.aesoltec.mikhmon.ui.i18n.LocalLang
import com.aesoltec.mikhmon.ui.i18n.LocalLanguage
import com.aesoltec.mikhmon.ui.components.IdleTimeoutEffect
import com.aesoltec.mikhmon.ui.screens.AdminLoginScreen
import com.aesoltec.mikhmon.ui.screens.RouterEditScreen
import com.aesoltec.mikhmon.ui.screens.RouterListScreen
import com.aesoltec.mikhmon.ui.theme.MikhmonTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as MikhmonApplication).container
        setContent {
            val vm: AppViewModel = viewModel(factory = AppViewModel.factory(container))
            MikhmonRoot(vm)
        }
    }
}

/**
 * Racine de l'application: accès admin Mikhmon, liste des routeurs, puis UI
 * connectée au routeur sélectionné.
 */
@Composable
private fun MikhmonRoot(vm: AppViewModel) {
    val language by vm.language.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val loggedIn by vm.adminLoggedIn.collectAsStateWithLifecycle()
    val session by vm.sessionState.collectAsStateWithLifecycle()

    var showRouterEditor by remember { mutableStateOf(false) }
    var discovered by remember { mutableStateOf<DiscoveredRouter?>(null) }
    var editingProfileId by remember { mutableStateOf<String?>(null) }

    MikhmonTheme(themeKey = theme) {
        CompositionLocalProvider(LocalLang provides vm.lang, LocalLanguage provides language) {
            if (!loggedIn) {
                AdminLoginScreen(vm, onLoggedIn = {})
            } else {
                IdleTimeoutEffect(vm) {
                    when {
                        showRouterEditor -> RouterEditScreen(
                            vm, editingProfileId, discovered,
                            onBack = { showRouterEditor = false; editingProfileId = null; discovered = null },
                        )
                        session !is RouterSessionState.Connected -> RouterListScreen(
                            vm,
                            onConnected = {},
                            onEditProfile = { id -> discovered = null; editingProfileId = id; showRouterEditor = true },
                            onAddDiscovered = { discovered = it; editingProfileId = null; showRouterEditor = true },
                            onLogout = { vm.logoutAdmin() },
                        )
                        else -> MainShell(
                            vm,
                            onEditProfile = {
                                editingProfileId = (session as? RouterSessionState.Connected)?.profile?.id
                                showRouterEditor = true
                            },
                            onDisconnect = { vm.disconnect() },
                        )
                    }
                }
            }
        }
    }
}

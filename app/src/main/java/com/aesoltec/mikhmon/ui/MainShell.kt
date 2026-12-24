package com.aesoltec.mikhmon.ui

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navOptions
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.aesoltec.mikhmon.domain.RouterSessionState
import com.aesoltec.mikhmon.ui.components.MikhmonDrawer
import com.aesoltec.mikhmon.ui.navigation.Routes
import com.aesoltec.mikhmon.ui.screens.ppp.PppScreen
import com.aesoltec.mikhmon.ui.screens.dashboard.DashboardScreen
import com.aesoltec.mikhmon.ui.screens.quickprint.QuickPrintScreen
import com.aesoltec.mikhmon.ui.screens.report.ReportsScreen
import com.aesoltec.mikhmon.ui.screens.router.ActiveScreen
import com.aesoltec.mikhmon.ui.screens.router.BindingsScreen
import com.aesoltec.mikhmon.ui.screens.router.CookiesScreen
import com.aesoltec.mikhmon.ui.screens.router.DhcpLeasesScreen
import com.aesoltec.mikhmon.ui.screens.router.HostsScreen
import com.aesoltec.mikhmon.ui.screens.router.LogScreen
import com.aesoltec.mikhmon.ui.screens.profiles.ProfilesScreen
import com.aesoltec.mikhmon.ui.screens.router.SchedulerScreen
import com.aesoltec.mikhmon.ui.screens.settings.AboutScreen
import com.aesoltec.mikhmon.ui.screens.settings.SettingsScreen
import com.aesoltec.mikhmon.ui.screens.traffic.TrafficScreen
import com.aesoltec.mikhmon.ui.screens.users.HotspotUsersScreen
import com.aesoltec.mikhmon.ui.screens.voucher.VoucherEditorScreen
import com.aesoltec.mikhmon.ui.screens.voucher.VouchersScreen
import com.aesoltec.mikhmon.ui.screens.voucher.VoucherProfilesScreen
import kotlinx.coroutines.launch

/** Coquille principale: tiroir de navigation + graphe d'écrans Mikhmon. */
@Composable
fun MainShell(
    vm: AppViewModel,
    onEditProfile: () -> Unit,
    onDisconnect: () -> Unit,
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val session by vm.sessionState.collectAsStateWithLifecycle()
    val connected = session as? RouterSessionState.Connected
    val openDrawer: () -> Unit = { scope.launch { drawerState.open() } }

    fun navigate(route: String) {
        if (route == currentRoute) return
        navController.navigate(
            if (route == Routes.VOUCHER_GENERATE) "voucher_generate" else route,
            navOptions {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            },
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            MikhmonDrawer(
                profileName = connected?.profile?.name.orEmpty(),
                identity = connected?.identity.orEmpty(),
                currentRoute = currentRoute,
                onNavigate = { route ->
                    scope.launch { drawerState.close() }
                    navigate(route)
                },
                onEditProfile = {
                    scope.launch { drawerState.close() }
                    onEditProfile()
                },
                onDisconnect = {
                    scope.launch { drawerState.close() }
                    onDisconnect()
                },
            )
        },
    ) {
        NavHost(navController = navController, startDestination = Routes.DASHBOARD) {
            composable(Routes.PPP) { PppScreen(vm, openDrawer) }
            composable(Routes.DASHBOARD) { DashboardScreen(vm, openDrawer, ::navigate) }
            composable(Routes.USERS) {
                HotspotUsersScreen(vm, openDrawer, onGenerate = { profile ->
                    navController.navigate("voucher_generate?profile=${Uri.encode(profile)}")
                })
            }
            composable(Routes.USERS_ADD) { HotspotUsersScreen(vm, openDrawer, startAdd = true, onGenerate = { profile -> navController.navigate("voucher_generate?profile=${Uri.encode(profile)}") }) }
            composable(Routes.PROFILES) { ProfilesScreen(vm, openDrawer) }
            composable(Routes.PROFILES_ADD) { ProfilesScreen(vm, openDrawer, startAdd = true) }
            composable(Routes.ACTIVE) { ActiveScreen(vm, openDrawer) }
            composable(Routes.HOSTS) { HostsScreen(vm, openDrawer) }
            composable(Routes.COOKIES) { CookiesScreen(vm, openDrawer) }
            composable(Routes.BINDINGS) { BindingsScreen(vm, openDrawer) }
            composable(Routes.LOG) { LogScreen(vm, openDrawer) }
            composable(Routes.DHCP) { DhcpLeasesScreen(vm, openDrawer) }
            composable(Routes.SCHEDULER) { SchedulerScreen(vm, openDrawer) }
            composable(Routes.VOUCHERS) {
                VoucherProfilesScreen(vm, openDrawer,
                    onOpen = { profile -> navController.navigate("users_profile?profile=${Uri.encode(profile)}") },
                    onGenerate = { profile -> navController.navigate("voucher_generate?profile=${Uri.encode(profile)}") },
                )
            }
            composable(Routes.VOUCHER_GENERATE, arguments = listOf(navArgument("profile") { type = NavType.StringType; defaultValue = "" })) { entry ->
                VouchersScreen(vm, openDrawer, entry.arguments?.getString("profile").orEmpty(),
                    onClose = { if (!navController.popBackStack()) navigate(Routes.DASHBOARD) },
                    onUsers = { navigate(Routes.USERS) })
            }
            composable(Routes.USERS_PROFILE, arguments = listOf(navArgument("profile") { type = NavType.StringType; defaultValue = "all" })) { entry ->
                HotspotUsersScreen(vm, openDrawer, initialProfile = entry.arguments?.getString("profile") ?: "all",
                    onGenerate = { profile -> navController.navigate("voucher_generate?profile=${Uri.encode(profile)}") })
            }
            composable(Routes.VOUCHER_EDITOR) { VoucherEditorScreen(vm, openDrawer) }
            composable(Routes.QUICK_PRINT) { QuickPrintScreen(vm, openDrawer) }
            composable(Routes.REPORTS) { ReportsScreen(vm, openDrawer) }
            composable(Routes.USER_LOG) { ReportsScreen(vm, openDrawer, userLog = true) }
            composable(Routes.TRAFFIC) { TrafficScreen(vm, openDrawer) }
            composable(Routes.SETTINGS) { SettingsScreen(vm, openDrawer) }
            composable(Routes.ABOUT) { AboutScreen(vm, openDrawer) }
        }
    }
}

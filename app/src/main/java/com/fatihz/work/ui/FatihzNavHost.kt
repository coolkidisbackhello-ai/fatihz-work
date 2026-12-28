package com.fatihz.work.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.*
import com.fatihz.work.proxy.ProxyConfig
import com.fatihz.work.ui.screens.*
import com.fatihz.work.ui.theme.*

@Composable
fun FatihzNavHost(
    vm: FatihzViewModel,
    onCreateWorkProfile: () -> Unit,
    onImportApk: () -> Unit,
    onRequestVpnConnect: (ProxyConfig) -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "home"

    val items = listOf(
        Triple("home", "Home", Icons.Default.Home),
        Triple("clone", "Clone Apps", Icons.Default.ContentCopy),
        Triple("work", "Work Apps", Icons.Default.Work),
        Triple("proxy", "Proxy", Icons.Default.VpnKey),
        Triple("settings", "Settings", Icons.Default.Settings)
    )

    Scaffold(
        containerColor = BgBlack,
        bottomBar = {
            NavigationBar(containerColor = CardDark) {
                items.forEach { (r, label, icon) ->
                    NavigationBarItem(
                        selected = route == r,
                        onClick = {
                            navController.navigate(r) {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = NeonBlue,
                            selectedTextColor = NeonBlue,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted,
                            indicatorColor = CardBorder
                        )
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(padding)
        ) {
            composable("home") {
                HomeScreen(
                    vm = vm,
                    onCreateWorkProfile = onCreateWorkProfile,
                    onNavigate = { navController.navigate(it) },
                    onImportApk = onImportApk
                )
            }
            composable("clone") { CloneAppsScreen(vm = vm, onImportApk = onImportApk) }
            composable("work") { WorkAppsScreen(vm = vm) }
            composable("proxy") { ProxyScreen(vm = vm, onRequestVpnConnect = onRequestVpnConnect) }
            composable("settings") { SettingsScreen(vm = vm) }
        }
    }
}

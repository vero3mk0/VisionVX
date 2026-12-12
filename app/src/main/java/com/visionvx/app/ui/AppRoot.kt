package com.visionvx.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.visionvx.app.R
import com.visionvx.app.data.VxStore
import com.visionvx.app.ui.screens.CrosshairScreen
import com.visionvx.app.ui.screens.DeviceScreen
import com.visionvx.app.ui.screens.GraphicsScreen
import com.visionvx.app.ui.screens.HomeScreen
import com.visionvx.app.ui.screens.IpadScreen
import com.visionvx.app.ui.screens.OnboardingScreen
import com.visionvx.app.ui.screens.OverlayScreen
import com.visionvx.app.ui.screens.PerformanceScreen
import com.visionvx.app.ui.screens.SensitivityScreen
import com.visionvx.app.ui.screens.SettingsScreen
import com.visionvx.app.ui.screens.SoundRadarScreen
import com.visionvx.app.ui.screens.TipsScreen
import com.visionvx.app.ui.screens.VoiceScreen
import com.visionvx.app.ui.theme.Neon
import com.visionvx.app.ui.theme.VxBlack
import com.visionvx.app.ui.theme.VxCharcoal
import com.visionvx.app.ui.theme.VxMuted

private data class TabItem(val route: String, @StringRes val label: Int, val icon: ImageVector)

private val TABS = listOf(
    TabItem(Routes.HOME, R.string.nav_home, Icons.Filled.Home),
    TabItem(Routes.SENSITIVITY, R.string.nav_sensitivity, Icons.Filled.Tune),
    TabItem(Routes.GRAPHICS, R.string.nav_graphics, Icons.Filled.AutoGraph),
    TabItem(Routes.PERFORMANCE, R.string.nav_performance, Icons.Filled.Memory),
    TabItem(Routes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings),
)

private val TAB_ROUTES = TABS.map { it.route }

/**
 * Root of the app. Shows onboarding first, then the navigation graph. The five main
 * tabs use the bottom bar; the other screens open from feature cards with a back arrow.
 * A faint matrix background sits behind every main screen.
 */
@Composable
fun AppRoot(store: VxStore, route: String?, onRouteHandled: () -> Unit) {
    if (!store.onboardingDone) {
        OnboardingScreen(store = store)
        return
    }

    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    val onTab = current in TAB_ROUTES

    // Deep link from the floating overlay or the home widget (e.g. open Sensitivity).
    LaunchedEffect(route) {
        if (route != null) {
            navController.navigate(route) { launchSingleTop = true }
            onRouteHandled()
        }
    }

    val back: () -> Unit = { navController.popBackStack() }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        MatrixRain()
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = { if (onTab) TabBar(navController, current) },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier.padding(padding),
            ) {
                composable(Routes.HOME) {
                    HomeScreen(store = store, onOpen = { navController.navigate(it) })
                }
                composable(Routes.SENSITIVITY) {
                    SensitivityScreen(store = store)
                }
                composable(Routes.GRAPHICS) {
                    GraphicsScreen(onOpen = { navController.navigate(it) })
                }
                composable(Routes.PERFORMANCE) {
                    PerformanceScreen()
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(store = store, onOpen = { navController.navigate(it) })
                }
                composable(Routes.DEVICE) { DeviceScreen(onBack = back) }
                composable(Routes.IPAD) { IpadScreen(onBack = back) }
                composable(Routes.OVERLAY) { OverlayScreen(store = store, onBack = back) }
                composable(Routes.CROSSHAIR) { CrosshairScreen(store = store, onBack = back) }
                composable(Routes.SOUND) { SoundRadarScreen(store = store, onBack = back) }
                composable(Routes.VOICE) { VoiceScreen(store = store, onBack = back) }
                composable(Routes.TIPS) { TipsScreen(onBack = back) }
            }
        }
    }
}

@Composable
private fun TabBar(navController: NavHostController, current: String?) {
    NavigationBar(containerColor = VxCharcoal, tonalElevation = 0.dp) {
        TABS.forEach { tab ->
            NavigationBarItem(
                selected = current == tab.route,
                onClick = {
                    navController.navigate(tab.route) {
                        popUpTo(Routes.HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = VxBlack,
                    selectedTextColor = Neon,
                    indicatorColor = Neon,
                    unselectedIconColor = VxMuted,
                    unselectedTextColor = VxMuted,
                ),
            )
        }
    }
}

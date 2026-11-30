package com.example.sortit.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.sortit.AppContainer
import com.example.sortit.core.util.SortItLogger
import com.example.sortit.feature.history.HistoryScreen
import com.example.sortit.feature.history.HistoryViewModel
import com.example.sortit.feature.home.HomeScreen
import com.example.sortit.feature.home.HomeViewModel
import com.example.sortit.feature.learn.LearnScreen
import com.example.sortit.feature.learn.LearnViewModel
import com.example.sortit.feature.map.CampusMapScreen
import com.example.sortit.feature.map.CampusMapViewModel
import com.example.sortit.feature.result.ResultScreen
import com.example.sortit.feature.result.ResultViewModel
import com.example.sortit.feature.scan.ScanScreen
import com.example.sortit.feature.scan.ScanViewModel
import com.example.sortit.feature.settings.SettingsScreen
import com.example.sortit.feature.settings.SettingsViewModel

sealed class SortItDestination(val route: String) {
    data object Home : SortItDestination("home")
    data object Scan : SortItDestination("scan")
    data object Learn : SortItDestination("learn")
    data object History : SortItDestination("history")
    data object CampusMap : SortItDestination("campus_map")
    data object Settings : SortItDestination("settings")
    data object Result : SortItDestination("result/{scanId}") {
        fun createRoute(scanId: Long): String = "result/$scanId"
    }
}

private data class BottomNavTab(
    val destination: SortItDestination,
    val label: String,
    val icon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavTab(SortItDestination.Home, "Home", Icons.Outlined.Home),
    BottomNavTab(SortItDestination.Scan, "Scan", Icons.Outlined.CameraAlt),
    BottomNavTab(SortItDestination.Learn, "Learn", Icons.AutoMirrored.Outlined.MenuBook),
    BottomNavTab(SortItDestination.History, "History", Icons.Outlined.History),
    BottomNavTab(SortItDestination.CampusMap, "Bins", Icons.Outlined.LocationOn)
)

@Composable
fun SortItApp(
    appContainer: AppContainer,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route

    SideEffect {
        SortItLogger.d("Nav", "Active route: $currentRoute")
    }

    val showBottomBar = bottomTabs.any { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.destination.route } == true
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == tab.destination.route
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(tab.destination.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = SortItDestination.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(SortItDestination.Home.route) {
                val vm: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(appContainer.wasteRepository)
                )
                HomeScreen(
                    viewModel = vm,
                    onScanClick = { navigateTopLevel(SortItDestination.Scan.route) },
                    onBrowseGuideClick = { navigateTopLevel(SortItDestination.Learn.route) },
                    onFindBinClick = { navigateTopLevel(SortItDestination.CampusMap.route) },
                    onOpenRecentScan = { scanId ->
                        navController.navigate(SortItDestination.Result.createRoute(scanId))
                    },
                    onSettingsClick = {
                        navController.navigate(SortItDestination.Settings.route)
                    }
                )
            }

            composable(SortItDestination.Scan.route) {
                val vm: ScanViewModel = viewModel(
                    factory = ScanViewModel.Factory(appContainer.wasteRepository)
                )
                ScanScreen(
                    viewModel = vm,
                    onNavigateToResult = { scanId ->
                        navController.navigate(SortItDestination.Result.createRoute(scanId))
                    },
                    onSettingsClick = {
                        navController.navigate(SortItDestination.Settings.route)
                    }
                )
            }

            composable(SortItDestination.Learn.route) {
                val vm: LearnViewModel = viewModel(
                    factory = LearnViewModel.Factory(appContainer.wasteRepository)
                )
                LearnScreen(
                    viewModel = vm,
                    onSettingsClick = {
                        navController.navigate(SortItDestination.Settings.route)
                    }
                )
            }

            composable(SortItDestination.History.route) {
                val vm: HistoryViewModel = viewModel(
                    factory = HistoryViewModel.Factory(appContainer.wasteRepository)
                )
                HistoryScreen(
                    viewModel = vm,
                    onOpenScanResult = { scanId ->
                        navController.navigate(SortItDestination.Result.createRoute(scanId))
                    },
                    onSettingsClick = {
                        navController.navigate(SortItDestination.Settings.route)
                    }
                )
            }

            composable(SortItDestination.CampusMap.route) {
                val vm: CampusMapViewModel = viewModel(
                    factory = CampusMapViewModel.Factory(
                        appContainer.wasteRepository,
                        appContainer.locationRepository
                    )
                )
                CampusMapScreen(
                    viewModel = vm,
                    onSettingsClick = {
                        navController.navigate(SortItDestination.Settings.route)
                    }
                )
            }

            composable(
                route = SortItDestination.Result.route,
                arguments = listOf(navArgument("scanId") { type = NavType.LongType })
            ) {
                val vm: ResultViewModel = viewModel(
                    factory = ResultViewModel.Factory(appContainer.wasteRepository)
                )
                ResultScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onOpenGuide = { navigateTopLevel(SortItDestination.Learn.route) },
                    onFindNearestBin = { navigateTopLevel(SortItDestination.CampusMap.route) }
                )
            }

            composable(SortItDestination.Settings.route) {
                val vm: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.Factory(appContainer.wasteRepository)
                )
                SettingsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

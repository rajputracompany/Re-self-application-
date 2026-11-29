package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.focus.PermissionHelper
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HomeViewModel
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.MusicViewModel
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.UsageScreen
import com.example.ui.theme.NothingRed
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class TopLevelDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopLevelDestinations = listOf(
    TopLevelDestination(HomeRoute, "HOME", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopLevelDestination(FocusRoute, "FOCUS", Icons.Filled.Shield, Icons.Outlined.Shield, "nav_focus"),
    TopLevelDestination(UsageRoute, "USAGE", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_usage"),
    TopLevelDestination(MusicRoute, "MUSIC", Icons.Filled.MusicNote, Icons.Outlined.MusicNote, "nav_music")
)

@Composable
fun ReSelfNavHost(
    openPlayerTrigger: Int = 0
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val musicViewModel: MusicViewModel = hiltViewModel()
    val homeViewModel: HomeViewModel = hiltViewModel()

    val playbackState by musicViewModel.playbackState.collectAsStateWithLifecycle()
    val settings by homeViewModel.focusSettings.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val isTopLevel = currentDestination?.let { dest ->
        dest.hasRoute(HomeRoute::class) ||
            dest.hasRoute(FocusRoute::class) ||
            dest.hasRoute(UsageRoute::class) ||
            dest.hasRoute(MusicRoute::class)
    } ?: true

    val startAtOnboarding = !settings.onboardingDismissed && !PermissionHelper.getStatus(context).allFocusPermissionsGranted
    val startRoute: Any = if (startAtOnboarding) OnboardingRoute else HomeRoute

    LaunchedEffect(openPlayerTrigger) {
        if (openPlayerTrigger > 0) {
            navController.navigate(PlayerRoute) {
                launchSingleTop = true
            }
        }
    }

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = PureBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (isTopLevel && !useRail) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PureBlack)
                    ) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            onOpenPlayer = { navController.navigate(PlayerRoute) },
                            onOpenLibrary = { navigateTopLevel(MusicRoute) },
                            onTogglePlayPause = musicViewModel::togglePlayPause,
                            onSkipNext = musicViewModel::skipNext
                        )
                        HorizontalDivider(thickness = 1.dp, color = OutlineSubtle)
                        NavigationBar(
                            containerColor = PureBlack,
                            contentColor = TextPrimary,
                            tonalElevation = 0.dp
                        ) {
                            TopLevelDestinations.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.hasRoute(dest.route::class)
                                } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    modifier = Modifier.testTag(dest.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NothingRed,
                                        selectedTextColor = TextPrimary,
                                        indicatorColor = SurfaceElevated,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useRail) {
                    NavigationRail(
                        containerColor = PureBlack,
                        contentColor = TextPrimary,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.hasRoute(dest.route::class)
                            } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                modifier = Modifier.testTag(dest.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NothingRed,
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = SurfaceElevated,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(),
                        thickness = 1.dp,
                        color = OutlineSubtle
                    )
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        NavHost(
                            navController = navController,
                            startDestination = startRoute
                        ) {
                            composable<HomeRoute> {
                                HomeScreen(
                                    onOpenUsage = { navigateTopLevel(UsageRoute) },
                                    onOpenFocus = { navigateTopLevel(FocusRoute) },
                                    onOpenOnboarding = { navController.navigate(OnboardingRoute) },
                                    viewModel = homeViewModel
                                )
                            }

                            composable<FocusRoute> {
                                FocusScreen(
                                    onOpenOnboarding = { navController.navigate(OnboardingRoute) }
                                )
                            }

                            composable<UsageRoute> {
                                UsageScreen()
                            }

                            composable<MusicRoute> {
                                MusicScreen(
                                    viewModel = musicViewModel,
                                    onOpenPlayer = { navController.navigate(PlayerRoute) }
                                )
                            }

                            composable<PlayerRoute> {
                                PlayerScreen(
                                    viewModel = musicViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable<OnboardingRoute> {
                                OnboardingScreen(
                                    canNavigateBack = navController.previousBackStackEntry != null,
                                    onFinished = {
                                        if (navController.previousBackStackEntry != null) {
                                            navController.popBackStack()
                                        } else {
                                            navController.navigate(HomeRoute) {
                                                popUpTo(OnboardingRoute) { inclusive = true }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (isTopLevel && useRail) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            onOpenPlayer = { navController.navigate(PlayerRoute) },
                            onOpenLibrary = { navigateTopLevel(MusicRoute) },
                            onTogglePlayPause = musicViewModel::togglePlayPause,
                            onSkipNext = musicViewModel::skipNext
                        )
                    }
                }
            }
        }
    }
}

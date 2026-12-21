package com.example.presentation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.di.AppContainer
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.ThemePreference
import com.example.navigation.AppDestination
import com.example.navigation.PharmaNavHost
import com.example.presentation.showcase.ShowcaseViewModel

@Composable
fun PharmaApp(
    appContainer: AppContainer,
    navController: NavHostController = rememberNavController(),
    showcaseViewModel: ShowcaseViewModel = viewModel(
        factory = ShowcaseViewModel.Factory(appContainer.showcasePreferencesRepository)
    )
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppDestination.Home.route
    val uiState by showcaseViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(currentRoute) {
        showcaseViewModel.recordRouteVisited(currentRoute)
    }

    val isDestinationSelected: (AppDestination) -> Boolean = { destination ->
        when {
            currentRoute == destination.route -> true
            destination == AppDestination.Explorer &&
                currentRoute == AppDestination.ROUTE_SECTION_PREVIEW_PATTERN -> true
            else -> false
        }
    }

    val navigateTopLevel: (AppDestination) -> Unit = { destination ->
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        if (useNavigationRail) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = PharmaTheme.extendedColors.cardSurface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        Spacer(modifier = Modifier.height(PharmaTheme.spacing.md))
                        AppDestination.topLevelDestinations.forEach { destination ->
                            val selected = isDestinationSelected(destination)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = stringResource(destination.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(destination.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = PharmaTheme.extendedColors.successContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(destination.testTag)
                            )
                        }
                    }

                    PharmaNavHost(
                        navController = navController,
                        exploredSectionIds = uiState.preferences.exploredSectionIds,
                        themePreference = uiState.preferences.themePreference,
                        onNavigateToDestination = navigateTopLevel,
                        onMarkSectionExplored = showcaseViewModel::markSectionExplored,
                        onSelectTheme = showcaseViewModel::setThemePreference,
                        onResetExploration = showcaseViewModel::resetExplorationProgress,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = PharmaTheme.extendedColors.cardSurface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppDestination.topLevelDestinations.forEach { destination ->
                            val selected = isDestinationSelected(destination)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = stringResource(destination.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(destination.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = PharmaTheme.extendedColors.successContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(destination.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                PharmaNavHost(
                    navController = navController,
                    exploredSectionIds = uiState.preferences.exploredSectionIds,
                    themePreference = uiState.preferences.themePreference,
                    onNavigateToDestination = navigateTopLevel,
                    onMarkSectionExplored = showcaseViewModel::markSectionExplored,
                    onSelectTheme = showcaseViewModel::setThemePreference,
                    onResetExploration = showcaseViewModel::resetExplorationProgress,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

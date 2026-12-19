package com.example.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.core.di.AppContainer
import com.example.presentation.home.HomeRoute
import com.example.presentation.identity.DesignIdentityScreen
import com.example.presentation.system.SystemInfoRoute

@Composable
fun PharmaNavHost(
    navController: NavHostController,
    appContainer: AppContainer,
    onNavigateToDestination: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = AppDestination.Home.route,
        modifier = modifier,
        enterTransition = { fadeIn(animationSpec = tween(220)) },
        exitTransition = { fadeOut(animationSpec = tween(180)) }
    ) {
        composable(route = AppDestination.Home.route) {
            HomeRoute(
                appContainer = appContainer,
                onNavigateToSystem = { onNavigateToDestination(AppDestination.System) },
                onNavigateToIdentity = { onNavigateToDestination(AppDestination.Identity) }
            )
        }
        composable(route = AppDestination.System.route) {
            SystemInfoRoute(appContainer = appContainer)
        }
        composable(route = AppDestination.Identity.route) {
            DesignIdentityScreen()
        }
    }
}

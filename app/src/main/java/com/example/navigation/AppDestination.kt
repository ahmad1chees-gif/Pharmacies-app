package com.example.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

sealed class AppDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    data object Home : AppDestination(
        route = ROUTE_HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home_item"
    )

    data object System : AppDestination(
        route = ROUTE_SYSTEM,
        labelRes = R.string.nav_system,
        selectedIcon = Icons.Filled.AccountTree,
        unselectedIcon = Icons.Outlined.AccountTree,
        testTag = "nav_system_item"
    )

    data object Identity : AppDestination(
        route = ROUTE_IDENTITY,
        labelRes = R.string.nav_identity,
        selectedIcon = Icons.Filled.Palette,
        unselectedIcon = Icons.Outlined.Palette,
        testTag = "nav_identity_item"
    )

    companion object {
        const val ROUTE_HOME = "home"
        const val ROUTE_SYSTEM = "system"
        const val ROUTE_IDENTITY = "identity"

        val topLevelDestinations: List<AppDestination> by lazy {
            listOf(Home, System, Identity)
        }
    }
}

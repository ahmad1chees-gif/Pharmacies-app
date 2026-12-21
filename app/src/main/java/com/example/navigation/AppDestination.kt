package com.example.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

/**
 * Navigation destinations for the Pharmaceutical Ecosystem Promotional Showcase.
 * Internal engineering screens (System / Identity) are deliberately excluded from
 * the pharmacist-facing navigation experience while their source files remain preserved.
 */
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

    data object Explorer : AppDestination(
        route = ROUTE_EXPLORER,
        labelRes = R.string.nav_explorer,
        selectedIcon = Icons.Filled.GridView,
        unselectedIcon = Icons.Outlined.GridView,
        testTag = "nav_explorer_item"
    )

    data object Benefits : AppDestination(
        route = ROUTE_BENEFITS,
        labelRes = R.string.nav_benefits,
        selectedIcon = Icons.Filled.WorkspacePremium,
        unselectedIcon = Icons.Outlined.WorkspacePremium,
        testTag = "nav_benefits_item"
    )

    data object About : AppDestination(
        route = ROUTE_ABOUT,
        labelRes = R.string.nav_about,
        selectedIcon = Icons.Filled.Info,
        unselectedIcon = Icons.Outlined.Info,
        testTag = "nav_about_item"
    )

    companion object {
        const val ROUTE_HOME = "showcase_home"
        const val ROUTE_EXPLORER = "explore_hub"
        const val ROUTE_BENEFITS = "benefits"
        const val ROUTE_ABOUT = "about"
        const val ARG_SECTION_ID = "sectionId"
        const val ROUTE_SECTION_PREVIEW_PATTERN = "section_preview/{$ARG_SECTION_ID}"

        fun sectionPreviewRoute(sectionId: String): String = "section_preview/$sectionId"

        val topLevelDestinations: List<AppDestination> by lazy {
            listOf(Home, Explorer, Benefits, About)
        }
    }
}

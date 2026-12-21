package com.example.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.domain.model.ThemePreference
import com.example.presentation.showcase.about.AboutScreen
import com.example.presentation.showcase.benefits.BenefitsScreen
import com.example.presentation.showcase.explorer.SectionPreviewScreen
import com.example.presentation.showcase.explorer.SystemExplorerScreen
import com.example.presentation.showcase.home.PromotionalHomeScreen
import com.example.presentation.showcase.modules.admin.PharmacyAdminShowcaseScreen
import com.example.presentation.showcase.modules.inventory.InventoryBatchesShowcaseScreen
import com.example.presentation.showcase.modules.medicines.MedicinesShowcaseScreen
import com.example.presentation.showcase.modules.pos.PosShowcaseScreen
import com.example.presentation.showcase.modules.purchasing.PurchasingSuppliersShowcaseScreen

@Composable
fun PharmaNavHost(
    navController: NavHostController,
    exploredSectionIds: Set<String>,
    themePreference: ThemePreference,
    onNavigateToDestination: (AppDestination) -> Unit,
    onMarkSectionExplored: (String) -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onResetExploration: () -> Unit,
    modifier: Modifier = Modifier
) {
    val openSection: (String) -> Unit = { sectionId ->
        navController.navigate(AppDestination.sectionPreviewRoute(sectionId)) {
            launchSingleTop = true
        }
    }

    val navigateBackFromSection: () -> Unit = {
        if (!navController.popBackStack()) {
            onNavigateToDestination(AppDestination.Explorer)
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppDestination.Home.route,
        modifier = modifier,
        enterTransition = { fadeIn(animationSpec = tween(220)) },
        exitTransition = { fadeOut(animationSpec = tween(180)) }
    ) {
        composable(route = AppDestination.Home.route) {
            PromotionalHomeScreen(
                exploredSectionIds = exploredSectionIds,
                onExploreAllSections = { onNavigateToDestination(AppDestination.Explorer) },
                onOpenSection = openSection,
                onOpenBenefits = { onNavigateToDestination(AppDestination.Benefits) },
                onOpenAbout = { onNavigateToDestination(AppDestination.About) }
            )
        }

        composable(route = AppDestination.Explorer.route) {
            SystemExplorerScreen(
                exploredSectionIds = exploredSectionIds,
                onOpenSection = openSection
            )
        }

        composable(
            route = AppDestination.ROUTE_SECTION_PREVIEW_PATTERN,
            arguments = listOf(
                navArgument(AppDestination.ARG_SECTION_ID) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val sectionId = backStackEntry.arguments?.getString(AppDestination.ARG_SECTION_ID).orEmpty()
            when (sectionId) {
                "sec_01" -> PharmacyAdminShowcaseScreen(
                    onMarkVisited = onMarkSectionExplored,
                    onOpenRelatedSection = openSection,
                    onBack = navigateBackFromSection
                )
                "sec_02" -> MedicinesShowcaseScreen(
                    onMarkVisited = onMarkSectionExplored,
                    onBack = navigateBackFromSection
                )
                "sec_03" -> InventoryBatchesShowcaseScreen(
                    onMarkVisited = onMarkSectionExplored,
                    onBack = navigateBackFromSection
                )
                "sec_04" -> PosShowcaseScreen(
                    onMarkVisited = onMarkSectionExplored,
                    onBack = navigateBackFromSection
                )
                "sec_05" -> PurchasingSuppliersShowcaseScreen(
                    onMarkVisited = onMarkSectionExplored,
                    onOpenInventorySection = { openSection("sec_03") },
                    onBack = navigateBackFromSection
                )
                else -> SectionPreviewScreen(
                    sectionId = sectionId,
                    onMarkVisited = onMarkSectionExplored,
                    onOpenRelatedSection = openSection,
                    onBack = navigateBackFromSection
                )
            }
        }

        composable(route = AppDestination.Benefits.route) {
            BenefitsScreen(
                onOpenSection = openSection,
                onExploreAllSections = { onNavigateToDestination(AppDestination.Explorer) }
            )
        }

        composable(route = AppDestination.About.route) {
            AboutScreen(
                themePreference = themePreference,
                exploredCount = exploredSectionIds.size,
                onSelectTheme = onSelectTheme,
                onResetExploration = onResetExploration
            )
        }
    }
}

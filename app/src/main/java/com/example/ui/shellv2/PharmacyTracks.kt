package com.example.ui.shellv2

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule

/**
 * The 4 approved operational tracks for Pharmacy OS (V9.1 & owner decision).
 * Organizes the unified operating environment into clear daily pharmacist workflows
 * without hiding or deleting any existing capability.
 */
enum class PharmacyTrack(
    val id: String,
    val titleAr: String,
    val shortTitleAr: String,
    val subtitleAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    LEADERSHIP_OPERATIONS(
        id = "track_leadership",
        titleAr = "القيادة والعمليات",
        shortTitleAr = "القيادة",
        subtitleAr = "لوحة التحكم، مركز العمليات، سجل التدقيق",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "v2_track_leadership"
    ),
    SALES_CARE(
        id = "track_sales_care",
        titleAr = "البيع والرعاية الصيدلانية",
        shortTitleAr = "البيع",
        subtitleAr = "نقطة البيع، دليل الأدوية، الوصفات",
        selectedIcon = Icons.Filled.PointOfSale,
        unselectedIcon = Icons.Outlined.PointOfSale,
        testTag = "v2_track_sales"
    ),
    SUPPLY_INVENTORY(
        id = "track_supply_inventory",
        titleAr = "سلسلة التوريد والمخزون",
        shortTitleAr = "التوريد",
        subtitleAr = "المشتريات الداخلية، GRN، المخزون والدفعات",
        selectedIcon = Icons.Filled.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
        testTag = "v2_track_supply"
    ),
    FINANCE_TEAM_IDENTITY(
        id = "track_finance_team",
        titleAr = "المالية والفريق والهوية",
        shortTitleAr = "المالية",
        subtitleAr = "المالية والتقارير، الورديات، الهوية والصلاحيات",
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTag = "v2_track_finance"
    );

    val destinations: List<PharmacyDestination>
        get() = PharmacyDestination.entries.filter { it.track == this }

    val primaryDestination: PharmacyDestination
        get() = destinations.first()
}

/**
 * Unified destinations across the 4 approved tracks.
 * Reuses existing [WorkspaceModule] screens during Phase 1 without modifying engine rules.
 */
enum class PharmacyDestination(
    val key: String,
    val track: PharmacyTrack,
    val module: WorkspaceModule,
    val titleAr: String,
    val shortTitleAr: String,
    val icon: ImageVector,
    val testTag: String,
    val legacyNavTag: String? = null
) {
    // Track 1: Leadership & Operations
    DASHBOARD(
        key = "dashboard",
        track = PharmacyTrack.LEADERSHIP_OPERATIONS,
        module = WorkspaceModule.ADMIN,
        titleAr = "لوحة التحكم التنفيذية",
        shortTitleAr = "لوحة التحكم",
        icon = Icons.Filled.Dashboard,
        testTag = "v2_dest_dashboard",
        legacyNavTag = "ws_nav_sec_01"
    ),
    OPERATIONS_CENTER(
        key = "operations",
        track = PharmacyTrack.LEADERSHIP_OPERATIONS,
        module = WorkspaceModule.DIGITAL_OFFICE,
        titleAr = "مركز العمليات والمكتب الرقمي",
        shortTitleAr = "مركز العمليات",
        icon = Icons.Filled.Tune,
        testTag = "v2_dest_operations",
        legacyNavTag = "ws_nav_sec_09"
    ),
    AUDIT_LOG(
        key = "audit_log",
        track = PharmacyTrack.LEADERSHIP_OPERATIONS,
        module = WorkspaceModule.ADMIN,
        titleAr = "سجل التدقيق",
        shortTitleAr = "سجل التدقيق",
        icon = Icons.Filled.History,
        testTag = "v2_dest_audit_log"
    ),

    // Track 2: Sales & Pharmaceutical Care
    POS(
        key = "pos",
        track = PharmacyTrack.SALES_CARE,
        module = WorkspaceModule.POS,
        titleAr = "نقطة البيع والفواتير والمرتجعات",
        shortTitleAr = "نقطة البيع",
        icon = Icons.Filled.PointOfSale,
        testTag = "v2_dest_pos",
        legacyNavTag = "ws_nav_sec_04"
    ),
    MEDICINES(
        key = "medicines",
        track = PharmacyTrack.SALES_CARE,
        module = WorkspaceModule.MEDICINES,
        titleAr = "دليل الأدوية والوحدات والأسعار",
        shortTitleAr = "الأدوية",
        icon = Icons.Filled.Medication,
        testTag = "v2_dest_medicines",
        legacyNavTag = "ws_nav_sec_02"
    ),
    PRESCRIPTIONS(
        key = "prescriptions",
        track = PharmacyTrack.SALES_CARE,
        module = WorkspaceModule.PRESCRIPTIONS,
        titleAr = "الوصفات والخدمات الصيدلانية",
        shortTitleAr = "الوصفات",
        icon = Icons.Filled.Description,
        testTag = "v2_dest_prescriptions",
        legacyNavTag = "ws_nav_sec_06"
    ),

    // Track 3: Supply & Inventory (strictly internal POs — no B2B / online ordering)
    INVENTORY(
        key = "inventory",
        track = PharmacyTrack.SUPPLY_INVENTORY,
        module = WorkspaceModule.INVENTORY,
        titleAr = "المخزون والدفعات وFEFO والجرد",
        shortTitleAr = "المخزون",
        icon = Icons.Filled.Inventory2,
        testTag = "v2_dest_inventory",
        legacyNavTag = "ws_nav_sec_03"
    ),
    PURCHASING(
        key = "purchasing",
        track = PharmacyTrack.SUPPLY_INVENTORY,
        module = WorkspaceModule.PURCHASING,
        titleAr = "الموردون والمشتريات الداخلية وGRN",
        shortTitleAr = "المشتريات",
        icon = Icons.Filled.LocalShipping,
        testTag = "v2_dest_purchasing",
        legacyNavTag = "ws_nav_sec_05"
    ),

    // Track 4: Finance, Team & Identity
    FINANCE(
        key = "finance",
        track = PharmacyTrack.FINANCE_TEAM_IDENTITY,
        module = WorkspaceModule.FINANCE,
        titleAr = "المالية والصندوق والذمم",
        shortTitleAr = "المالية",
        icon = Icons.Filled.AccountBalanceWallet,
        testTag = "v2_dest_finance",
        legacyNavTag = "ws_nav_sec_07"
    ),
    ANALYTICS(
        key = "analytics",
        track = PharmacyTrack.FINANCE_TEAM_IDENTITY,
        module = WorkspaceModule.ANALYTICS,
        titleAr = "التقارير والتحليلات",
        shortTitleAr = "التحليلات",
        icon = Icons.Filled.Analytics,
        testTag = "v2_dest_analytics",
        legacyNavTag = "ws_nav_sec_10"
    ),
    STAFF_SHIFTS(
        key = "staff_shifts",
        track = PharmacyTrack.FINANCE_TEAM_IDENTITY,
        module = WorkspaceModule.STAFF_SHIFTS,
        titleAr = "الموظفون والورديات",
        shortTitleAr = "الورديات",
        icon = Icons.Filled.Badge,
        testTag = "v2_dest_shifts",
        legacyNavTag = "ws_nav_sec_08"
    ),
    IDENTITY_ACCESS(
        key = "identity_access",
        track = PharmacyTrack.FINANCE_TEAM_IDENTITY,
        module = WorkspaceModule.ADMIN,
        titleAr = "الهوية والمستخدمون والصلاحيات",
        shortTitleAr = "الهوية",
        icon = Icons.Filled.FactCheck,
        testTag = "v2_dest_identity"
    );

    companion object {
        fun fromKey(key: String?): PharmacyDestination =
            key?.let { raw -> entries.firstOrNull { it.key == raw } } ?: DASHBOARD

        fun fromModule(module: WorkspaceModule): PharmacyDestination = when (module) {
            WorkspaceModule.ADMIN -> DASHBOARD
            WorkspaceModule.DIGITAL_OFFICE -> OPERATIONS_CENTER
            WorkspaceModule.POS -> POS
            WorkspaceModule.MEDICINES -> MEDICINES
            WorkspaceModule.PRESCRIPTIONS -> PRESCRIPTIONS
            WorkspaceModule.INVENTORY -> INVENTORY
            WorkspaceModule.PURCHASING -> PURCHASING
            WorkspaceModule.FINANCE -> FINANCE
            WorkspaceModule.ANALYTICS -> ANALYTICS
            WorkspaceModule.STAFF_SHIFTS -> STAFF_SHIFTS
        }
    }
}

/**
 * Type-safe route representation for [WorkspaceRouter] (zero extra serialization plugin required).
 */
sealed interface PharmacyRoute {
    val destination: PharmacyDestination

    data class Destination(override val destination: PharmacyDestination) : PharmacyRoute

    data class Entity(
        override val destination: PharmacyDestination,
        val entityId: String,
        val entityType: WorkspaceEntityType? = null,
        val tabHint: String? = null,
        val source: PharmacyDestination? = null
    ) : PharmacyRoute
}

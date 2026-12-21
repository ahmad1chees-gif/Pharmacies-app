package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.ui.graphics.vector.ImageVector

enum class WorkspaceGroup(val labelAr: String) {
    OVERVIEW("نظرة عامة"),
    DAILY_OPS("العمليات اليومية"),
    SUPPLY_FINANCE("التوريد والمالية"),
    OFFICE_INTELLIGENCE("المكتب والذكاء")
}

/**
 * Canonical 10 operational modules for the unified Pharmaceutical Ecosystem WorkspaceShell.
 * Uses stable route IDs matching section references emitted by [com.example.simulation.engine.SimulationSelectors].
 */
enum class WorkspaceModule(
    val id: String,
    val route: String,
    val numberLabel: String,
    val titleAr: String,
    val shortTitleAr: String,
    val subtitleAr: String,
    val group: WorkspaceGroup,
    val icon: ImageVector,
    val testTag: String,
    val targetPhaseLabel: String
) {
    ADMIN(
        id = "sec_01",
        route = "workspace/admin",
        numberLabel = "01",
        titleAr = "إدارة الصيدلية",
        shortTitleAr = "لوحة التحكم",
        subtitleAr = "نبض الصيدلية، التنبيهات الحية، الوردية، والأدوار",
        group = WorkspaceGroup.OVERVIEW,
        icon = Icons.Filled.Dashboard,
        testTag = "ws_nav_sec_01",
        targetPhaseLabel = "نشط • R2"
    ),
    MEDICINES(
        id = "sec_02",
        route = "workspace/medicines",
        numberLabel = "02",
        titleAr = "إدارة الأدوية والمنتجات",
        shortTitleAr = "الأدوية",
        subtitleAr = "الدليل الدوائي، الأسعار، والرصيد المتاح للبيع",
        group = WorkspaceGroup.DAILY_OPS,
        icon = Icons.Filled.Medication,
        testTag = "ws_nav_sec_02",
        targetPhaseLabel = "نشط • R3"
    ),
    INVENTORY(
        id = "sec_03",
        route = "workspace/inventory",
        numberLabel = "03",
        titleAr = "إدارة المخزون والدفعات",
        shortTitleAr = "المخزون",
        subtitleAr = "جدول الدفعات، الصلاحيات، وأوعية الكميات",
        group = WorkspaceGroup.DAILY_OPS,
        icon = Icons.Filled.Inventory2,
        testTag = "ws_nav_sec_03",
        targetPhaseLabel = "نشط • R3"
    ),
    POS(
        id = "sec_04",
        route = "workspace/pos",
        numberLabel = "04",
        titleAr = "المبيعات ونقطة البيع",
        shortTitleAr = "نقطة البيع",
        subtitleAr = "السلة النشطة، الفواتير الافتراضية، والمرتجعات",
        group = WorkspaceGroup.DAILY_OPS,
        icon = Icons.Filled.PointOfSale,
        testTag = "ws_nav_sec_04",
        targetPhaseLabel = "نشط • R3"
    ),
    PURCHASING(
        id = "sec_05",
        route = "workspace/purchasing",
        numberLabel = "05",
        titleAr = "المشتريات والموردون",
        shortTitleAr = "المشتريات",
        subtitleAr = "طلبات الشراء، الاستلام GRN، ودليل الموردين",
        group = WorkspaceGroup.SUPPLY_FINANCE,
        icon = Icons.Filled.LocalShipping,
        testTag = "ws_nav_sec_05",
        targetPhaseLabel = "نشط • R3"
    ),
    PRESCRIPTIONS(
        id = "sec_06",
        route = "workspace/prescriptions",
        numberLabel = "06",
        titleAr = "الوصفات والخدمات الصيدلانية",
        shortTitleAr = "الوصفات",
        subtitleAr = "إدارة الوصفات، الجرعات، والخدمات الاستشارية",
        group = WorkspaceGroup.DAILY_OPS,
        icon = Icons.Filled.Description,
        testTag = "ws_nav_sec_06",
        targetPhaseLabel = "نشط • R4"
    ),
    FINANCE(
        id = "sec_07",
        route = "workspace/finance",
        numberLabel = "07",
        titleAr = "الإدارة المالية",
        shortTitleAr = "المالية",
        subtitleAr = "ملخص الإيراد والتكلفة، الصندوق، والذمم",
        group = WorkspaceGroup.SUPPLY_FINANCE,
        icon = Icons.Filled.AccountBalanceWallet,
        testTag = "ws_nav_sec_07",
        targetPhaseLabel = "نشط • R4"
    ),
    STAFF_SHIFTS(
        id = "sec_08",
        route = "workspace/staff_shifts",
        numberLabel = "08",
        titleAr = "الموظفون والورديات",
        shortTitleAr = "الورديات",
        subtitleAr = "الوردية النشطة، الصندوق المتوقع، والجرد الأعمى",
        group = WorkspaceGroup.SUPPLY_FINANCE,
        icon = Icons.Filled.Badge,
        testTag = "ws_nav_sec_08",
        targetPhaseLabel = "نشط • R4"
    ),
    DIGITAL_OFFICE(
        id = "sec_09",
        route = "workspace/digital_office",
        numberLabel = "09",
        titleAr = "المكتب الرقمي",
        shortTitleAr = "المكتب الرقمي",
        subtitleAr = "الأرشيف الرقمي للمستندات والقوالب والمهام",
        group = WorkspaceGroup.OFFICE_INTELLIGENCE,
        icon = Icons.Filled.FolderOpen,
        testTag = "ws_nav_sec_09",
        targetPhaseLabel = "المرحلة R5"
    ),
    ANALYTICS(
        id = "sec_10",
        route = "workspace/analytics",
        numberLabel = "10",
        titleAr = "التحليلات وذكاء البيانات",
        shortTitleAr = "التحليلات",
        subtitleAr = "اتجاهات المبيعات، الأصناف النشطة، ومخاطر الصلاحية",
        group = WorkspaceGroup.OFFICE_INTELLIGENCE,
        icon = Icons.Filled.Analytics,
        testTag = "ws_nav_sec_10",
        targetPhaseLabel = "المرحلة R5"
    );

    companion object {
        val compactPrimaryDestinations: List<WorkspaceModule> = listOf(
            ADMIN, POS, INVENTORY, PURCHASING
        )

        val mediumRailDestinations: List<WorkspaceModule> = listOf(
            ADMIN, POS, MEDICINES, INVENTORY, PURCHASING, FINANCE
        )

        fun fromId(id: String): WorkspaceModule =
            entries.firstOrNull { it.id == id } ?: ADMIN

        fun grouped(): Map<WorkspaceGroup, List<WorkspaceModule>> =
            WorkspaceGroup.entries.associateWith { grp -> entries.filter { it.group == grp } }

        val adminIcon: ImageVector get() = Icons.Filled.AdminPanelSettings
    }
}

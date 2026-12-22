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
    SUPPLY_CLINICAL_FINANCE("التوريد والرعاية والمالية"),
    OFFICE_ANALYTICS("المكتب والتحليلات")
}

/**
 * Canonical 10 operational modules for the unified Pharmaceutical Ecosystem WorkspaceShell.
 * Uses stable route IDs matching section references emitted by [com.example.simulation.engine.SimulationSelectors].
 * Sidebar navigation strictly follows the Phase V2 canonical 1–10 workflow order.
 */
enum class WorkspaceModule(
    val id: String,
    val route: String,
    val numberLabel: String,
    val navOrder: Int,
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
        navOrder = 1,
        titleAr = "لوحة التحكم وإدارة الصيدلية",
        shortTitleAr = "لوحة التحكم",
        subtitleAr = "نبض الصيدلية، التنبيهات الحية، الوردية، والأدوار",
        group = WorkspaceGroup.OVERVIEW,
        icon = Icons.Filled.Dashboard,
        testTag = "ws_nav_sec_01",
        targetPhaseLabel = "نشط • R2"
    ),
    POS(
        id = "sec_04",
        route = "workspace/pos",
        numberLabel = "04",
        navOrder = 2,
        titleAr = "نقطة البيع والفواتير",
        shortTitleAr = "نقطة البيع",
        subtitleAr = "السلة النشطة، الفواتير الافتراضية، والمرتجعات",
        group = WorkspaceGroup.DAILY_OPS,
        icon = Icons.Filled.PointOfSale,
        testTag = "ws_nav_sec_04",
        targetPhaseLabel = "نشط • R3"
    ),
    MEDICINES(
        id = "sec_02",
        route = "workspace/medicines",
        numberLabel = "02",
        navOrder = 3,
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
        navOrder = 4,
        titleAr = "إدارة المخزون والدفعات",
        shortTitleAr = "المخزون",
        subtitleAr = "جدول الدفعات، الصلاحيات، وأوعية الكميات",
        group = WorkspaceGroup.DAILY_OPS,
        icon = Icons.Filled.Inventory2,
        testTag = "ws_nav_sec_03",
        targetPhaseLabel = "نشط • R3"
    ),
    PURCHASING(
        id = "sec_05",
        route = "workspace/purchasing",
        numberLabel = "05",
        navOrder = 5,
        titleAr = "المشتريات والموردون",
        shortTitleAr = "المشتريات والموردون",
        subtitleAr = "طلبات الشراء، الاستلام GRN، ودليل الموردين",
        group = WorkspaceGroup.SUPPLY_CLINICAL_FINANCE,
        icon = Icons.Filled.LocalShipping,
        testTag = "ws_nav_sec_05",
        targetPhaseLabel = "نشط • R3"
    ),
    PRESCRIPTIONS(
        id = "sec_06",
        route = "workspace/prescriptions",
        numberLabel = "06",
        navOrder = 6,
        titleAr = "الوصفات والخدمات الصيدلانية",
        shortTitleAr = "الوصفات والخدمات",
        subtitleAr = "إدارة الوصفات، الجرعات، والخدمات الاستشارية",
        group = WorkspaceGroup.SUPPLY_CLINICAL_FINANCE,
        icon = Icons.Filled.Description,
        testTag = "ws_nav_sec_06",
        targetPhaseLabel = "نشط • R4"
    ),
    FINANCE(
        id = "sec_07",
        route = "workspace/finance",
        numberLabel = "07",
        navOrder = 7,
        titleAr = "الإدارة المالية",
        shortTitleAr = "المالية",
        subtitleAr = "ملخص الإيراد والتكلفة، الصندوق، والذمم",
        group = WorkspaceGroup.SUPPLY_CLINICAL_FINANCE,
        icon = Icons.Filled.AccountBalanceWallet,
        testTag = "ws_nav_sec_07",
        targetPhaseLabel = "نشط • R4"
    ),
    STAFF_SHIFTS(
        id = "sec_08",
        route = "workspace/staff_shifts",
        numberLabel = "08",
        navOrder = 8,
        titleAr = "الموظفون والورديات",
        shortTitleAr = "الموظفون والورديات",
        subtitleAr = "الوردية النشطة، الصندوق المتوقع، والجرد الأعمى",
        group = WorkspaceGroup.SUPPLY_CLINICAL_FINANCE,
        icon = Icons.Filled.Badge,
        testTag = "ws_nav_sec_08",
        targetPhaseLabel = "نشط • R4"
    ),
    DIGITAL_OFFICE(
        id = "sec_09",
        route = "workspace/digital_office",
        numberLabel = "09",
        navOrder = 9,
        titleAr = "المكتب الرقمي",
        shortTitleAr = "المكتب الرقمي",
        subtitleAr = "مستعرض المستندات وسجل النشاط والمذكرات التشغيلية",
        group = WorkspaceGroup.OFFICE_ANALYTICS,
        icon = Icons.Filled.FolderOpen,
        testTag = "ws_nav_sec_09",
        targetPhaseLabel = "نشط • R5"
    ),
    ANALYTICS(
        id = "sec_10",
        route = "workspace/analytics",
        numberLabel = "10",
        navOrder = 10,
        titleAr = "التحليلات والتقارير",
        shortTitleAr = "التحليلات والتقارير",
        subtitleAr = "اتجاهات المبيعات، الأصناف النشطة، ومخاطر الصلاحية",
        group = WorkspaceGroup.OFFICE_ANALYTICS,
        icon = Icons.Filled.Analytics,
        testTag = "ws_nav_sec_10",
        targetPhaseLabel = "نشط • R5"
    );

    val navOrderLabel: String
        get() = navOrder.toString().padStart(2, '0')

    companion object {
        val sidebarNavigationOrder: List<WorkspaceModule> = entries.sortedBy { it.navOrder }

        val compactPrimaryDestinations: List<WorkspaceModule> = listOf(
            ADMIN, POS, MEDICINES, INVENTORY
        )

        val mediumRailDestinations: List<WorkspaceModule> = listOf(
            ADMIN, POS, MEDICINES, INVENTORY, PURCHASING, PRESCRIPTIONS
        )

        fun fromId(id: String): WorkspaceModule =
            entries.firstOrNull { it.id == id } ?: ADMIN

        fun grouped(): Map<WorkspaceGroup, List<WorkspaceModule>> =
            WorkspaceGroup.entries.associateWith { grp ->
                sidebarNavigationOrder.filter { it.group == grp }
            }

        val adminIcon: ImageVector get() = Icons.Filled.AdminPanelSettings
    }
}

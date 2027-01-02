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
import com.example.ui.components.PharmaEmoji

enum class WorkspaceGroup(val labelAr: String) {
    ADMIN_CENTER("الإدارة"),
    PHARMACY_OPS("عمليات الصيدلية"),
    SALES_POS("المبيعات ونقطة البيع"),
    INVENTORY_PURCHASING("المخزون والمشتريات"),
    FINANCE_CENTER("المالية"),
    REPORTS_TEAM("التقارير والفريق")
}

/**
 * Canonical 10 operational modules for the unified Pharmaceutical Ecosystem WorkspaceShell.
 * Uses stable route IDs matching section references emitted by [com.example.simulation.engine.SimulationSelectors].
 * Sidebar navigation groups the 10 modules into 6 logical pharmacy work centers while preserving
 * all stable module IDs, routes, and testTags.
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
    val emoji: String,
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
        group = WorkspaceGroup.ADMIN_CENTER,
        icon = Icons.Filled.Dashboard,
        emoji = PharmaEmoji.MODULE_ADMIN,
        testTag = "ws_nav_sec_01",
        targetPhaseLabel = "جاهز للاستكشاف"
    ),
    POS(
        id = "sec_04",
        route = "workspace/pos",
        numberLabel = "04",
        navOrder = 2,
        titleAr = "نقطة البيع والفواتير",
        shortTitleAr = "نقطة البيع",
        subtitleAr = "السلة النشطة، الفواتير الافتراضية، والمرتجعات",
        group = WorkspaceGroup.SALES_POS,
        icon = Icons.Filled.PointOfSale,
        emoji = PharmaEmoji.MODULE_POS,
        testTag = "ws_nav_sec_04",
        targetPhaseLabel = "جاهز للاستكشاف"
    ),
    MEDICINES(
        id = "sec_02",
        route = "workspace/medicines",
        numberLabel = "02",
        navOrder = 3,
        titleAr = "إدارة الأدوية والمنتجات",
        shortTitleAr = "الأدوية",
        subtitleAr = "الدليل الدوائي، الأسعار، والرصيد المتاح للبيع",
        group = WorkspaceGroup.PHARMACY_OPS,
        icon = Icons.Filled.Medication,
        emoji = PharmaEmoji.MODULE_MEDICINES,
        testTag = "ws_nav_sec_02",
        targetPhaseLabel = "جاهز للاستكشاف"
    ),
    INVENTORY(
        id = "sec_03",
        route = "workspace/inventory",
        numberLabel = "03",
        navOrder = 4,
        titleAr = "إدارة المخزون والدفعات",
        shortTitleAr = "المخزون",
        subtitleAr = "جدول الدفعات، الصلاحيات، وأوعية الكميات",
        group = WorkspaceGroup.INVENTORY_PURCHASING,
        icon = Icons.Filled.Inventory2,
        emoji = PharmaEmoji.MODULE_INVENTORY,
        testTag = "ws_nav_sec_03",
        targetPhaseLabel = "جاهز للاستكشاف"
    ),
    PURCHASING(
        id = "sec_05",
        route = "workspace/purchasing",
        numberLabel = "05",
        navOrder = 5,
        titleAr = "المشتريات والموردون",
        shortTitleAr = "المشتريات والموردون",
        subtitleAr = "طلبات الشراء، الاستلام GRN، ودليل الموردين",
        group = WorkspaceGroup.INVENTORY_PURCHASING,
        icon = Icons.Filled.LocalShipping,
        emoji = PharmaEmoji.MODULE_PURCHASING,
        testTag = "ws_nav_sec_05",
        targetPhaseLabel = "جاهز للاستكشاف"
    ),
    PRESCRIPTIONS(
        id = "sec_06",
        route = "workspace/prescriptions",
        numberLabel = "06",
        navOrder = 6,
        titleAr = "الوصفات والخدمات الصيدلانية",
        shortTitleAr = "الوصفات والخدمات",
        subtitleAr = "إدارة الوصفات، الجرعات، والخدمات الاستشارية",
        group = WorkspaceGroup.PHARMACY_OPS,
        icon = Icons.Filled.Description,
        emoji = PharmaEmoji.MODULE_PRESCRIPTIONS,
        testTag = "ws_nav_sec_06",
        targetPhaseLabel = "جاهز للاستكشاف"
    ),
    FINANCE(
        id = "sec_07",
        route = "workspace/finance",
        numberLabel = "07",
        navOrder = 7,
        titleAr = "الإدارة المالية",
        shortTitleAr = "المالية",
        subtitleAr = "ملخص الإيراد والتكلفة، الصندوق، والذمم",
        group = WorkspaceGroup.FINANCE_CENTER,
        icon = Icons.Filled.AccountBalanceWallet,
        emoji = PharmaEmoji.MODULE_FINANCE,
        testTag = "ws_nav_sec_07",
        targetPhaseLabel = "جاهز للاستكشاف"
    ),
    STAFF_SHIFTS(
        id = "sec_08",
        route = "workspace/staff_shifts",
        numberLabel = "08",
        navOrder = 8,
        titleAr = "الموظفون والورديات",
        shortTitleAr = "الموظفون والورديات",
        subtitleAr = "الوردية النشطة، الصندوق المتوقع، والجرد الأعمى",
        group = WorkspaceGroup.REPORTS_TEAM,
        icon = Icons.Filled.Badge,
        emoji = PharmaEmoji.MODULE_STAFF_SHIFTS,
        testTag = "ws_nav_sec_08",
        targetPhaseLabel = "جاهز للاستكشاف"
    ),
    DIGITAL_OFFICE(
        id = "sec_09",
        route = "workspace/digital_office",
        numberLabel = "09",
        navOrder = 9,
        titleAr = "المكتب الرقمي",
        shortTitleAr = "المكتب الرقمي",
        subtitleAr = "مستعرض المستندات وسجل النشاط والمذكرات التشغيلية",
        group = WorkspaceGroup.PHARMACY_OPS,
        icon = Icons.Filled.FolderOpen,
        emoji = PharmaEmoji.MODULE_DIGITAL_OFFICE,
        testTag = "ws_nav_sec_09",
        targetPhaseLabel = "جاهز للاستكشاف"
    ),
    ANALYTICS(
        id = "sec_10",
        route = "workspace/analytics",
        numberLabel = "10",
        navOrder = 10,
        titleAr = "التحليلات والتقارير",
        shortTitleAr = "التحليلات والتقارير",
        subtitleAr = "اتجاهات المبيعات، الأصناف النشطة، ومخاطر الصلاحية",
        group = WorkspaceGroup.REPORTS_TEAM,
        icon = Icons.Filled.Analytics,
        emoji = PharmaEmoji.MODULE_ANALYTICS,
        testTag = "ws_nav_sec_10",
        targetPhaseLabel = "جاهز للاستكشاف"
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

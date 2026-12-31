package com.example.systems.wholesaler.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.ui.graphics.vector.ImageVector

enum class WholesalerNavGroup(val labelAr: String) {
    COMMAND("مركز القيادة"),
    OPERATIONS("العمليات المستودعية والتوزيع"),
    COMMERCIAL("العملاء والذمم")
}

/**
 * Core foundation destinations for the Pharmaceutical Wholesaler Management System (Phase 3).
 *
 * Intentionally limited to real, seed-backed foundation screens without fake unimplemented modules.
 * All IDs and testTags strictly use the `wh_` prefix to avoid collision with Pharmacy (`sec_`/`ws_`).
 */
enum class WholesalerModule(
    val id: String,
    val route: String,
    val navOrder: Int,
    val titleAr: String,
    val shortTitleAr: String,
    val subtitleAr: String,
    val group: WholesalerNavGroup,
    val icon: ImageVector,
    val emoji: String,
    val testTag: String
) {
    DASHBOARD(
        id = "wh_01",
        route = "wholesaler/dashboard",
        navOrder = 1,
        titleAr = "لوحة تحكم المذخر",
        shortTitleAr = "لوحة التحكم",
        subtitleAr = "نبض التوزيع B2B، الطلبات الواردة، الذمم المدينة، وحالة المستودع",
        group = WholesalerNavGroup.COMMAND,
        icon = Icons.Filled.Dashboard,
        emoji = "🏭",
        testTag = "wh_nav_01"
    ),
    PRODUCTS_STOCK(
        id = "wh_02",
        route = "wholesaler/products_stock",
        navOrder = 2,
        titleAr = "المنتجات والمخزون المستودعي",
        shortTitleAr = "المخزون",
        subtitleAr = "الكتالوج بالجملة وأوعية الكميات المتاحة والمحجوزة والمعزولة",
        group = WholesalerNavGroup.OPERATIONS,
        icon = Icons.Filled.Inventory2,
        emoji = "📦",
        testTag = "wh_nav_02"
    ),
    ORDERS(
        id = "wh_03",
        route = "wholesaler/orders",
        navOrder = 3,
        titleAr = "طلبات الصيدليات الواردة",
        shortTitleAr = "الطلبات",
        subtitleAr = "مراجعة الطلبات، الحجز المخزني FEFO، التجهيز، وإصدار الفواتير",
        group = WholesalerNavGroup.OPERATIONS,
        icon = Icons.Filled.LocalShipping,
        emoji = "🚚",
        testTag = "wh_nav_03"
    ),
    CUSTOMERS(
        id = "wh_04",
        route = "wholesaler/customers",
        navOrder = 4,
        titleAr = "العملاء وسقوف الائتمان",
        shortTitleAr = "العملاء",
        subtitleAr = "دليل الصيدليات، السقوف الائتمانية، والأرصدة المستحقة",
        group = WholesalerNavGroup.COMMERCIAL,
        icon = Icons.Filled.Groups,
        emoji = "🏥",
        testTag = "wh_nav_04"
    ),
    INVOICES(
        id = "wh_05",
        route = "wholesaler/invoices",
        navOrder = 5,
        titleAr = "الفواتير والذمم المدينة",
        shortTitleAr = "الفواتير",
        subtitleAr = "فصل قيمة الفواتير الصادرة عن التحصيل الفعلي والمتبقي المستحق",
        group = WholesalerNavGroup.COMMERCIAL,
        icon = Icons.Filled.ReceiptLong,
        emoji = "🧾",
        testTag = "wh_nav_05"
    );

    val navOrderLabel: String
        get() = navOrder.toString().padStart(2, '0')

    companion object {
        val navigationOrder: List<WholesalerModule> = entries.sortedBy { it.navOrder }

        val compactPrimaryDestinations: List<WholesalerModule> = listOf(
            DASHBOARD, ORDERS, PRODUCTS_STOCK, CUSTOMERS
        )

        fun fromId(id: String?): WholesalerModule =
            entries.firstOrNull { it.id == id } ?: DASHBOARD

        fun grouped(): Map<WholesalerNavGroup, List<WholesalerModule>> =
            WholesalerNavGroup.entries.associateWith { grp ->
                navigationOrder.filter { it.group == grp }
            }
    }
}

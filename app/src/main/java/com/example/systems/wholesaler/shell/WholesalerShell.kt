package com.example.systems.wholesaler.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.systems.wholesaler.navigation.WholesalerModule
import com.example.systems.wholesaler.simulation.action.WholesalerAction
import com.example.systems.wholesaler.simulation.engine.WholesalerSelectors
import com.example.systems.wholesaler.simulation.engine.WholesalerStore
import com.example.systems.wholesaler.simulation.model.WholesalerActionResult
import com.example.systems.wholesaler.ui.WholesalerCustomersScreen
import com.example.systems.wholesaler.ui.WholesalerDashboardScreen
import com.example.systems.wholesaler.ui.WholesalerInvoicesScreen
import com.example.systems.wholesaler.ui.WholesalerOrdersScreen
import com.example.systems.wholesaler.ui.WholesalerProductsStockScreen
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DemoDataIndicator
import com.example.ui.components.PharmaInlineBanner
import kotlinx.coroutines.launch

/**
 * Independent responsive shell for the Pharmaceutical Wholesaler Management System (Phase 3).
 *
 * Distinct B2B identity using the shared design system:
 * - Subtle `scheme.tertiary` accents & `Icons.Outlined.Warehouse` mark.
 * - Live wholesale status chip (`N وارد • M قيد التجهيز`) — intentionally NO retail shift cashbox chip.
 * - Supports Compact (bottom bar + drawer), Medium (navigation rail + drawer), and Expanded (persistent sidebar).
 * - All testTags strictly use the `wh_` prefix to avoid collision with Pharmacy (`ws_`/`sec_`).
 */
@Composable
fun WholesalerShell(
    store: WholesalerStore,
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    motionPreference: MotionPreference,
    onSelectMotionPreference: (MotionPreference) -> Unit,
    onSwitchSystem: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by store.state.collectAsStateWithLifecycle()
    val summary = remember(state) { WholesalerSelectors.dashboardSummary(state) }

    var activeModuleId by rememberSaveable { mutableStateOf(WholesalerModule.DASHBOARD.id) }
    val activeModule = remember(activeModuleId) { WholesalerModule.fromId(activeModuleId) }
    var showControlSheet by rememberSaveable { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<Pair<String, BusinessStatusTone>?>(null) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val navigateTo: (WholesalerModule) -> Unit = { target ->
        activeModuleId = target.id
        if (drawerState.isOpen) {
            coroutineScope.launch { drawerState.close() }
        }
    }

    val dispatchWithFeedback: (WholesalerAction) -> WholesalerActionResult = { action ->
        val result = store.dispatch(action)
        feedbackBanner = when (result) {
            is WholesalerActionResult.Accepted -> result.summaryAr to BusinessStatusTone.SUCCESS
            is WholesalerActionResult.Rejected -> result.reasonAr to BusinessStatusTone.CRITICAL
        }
        result
    }

    // Back closes drawer first, then returns to Dashboard, then returns to System Gate.
    BackHandler {
        when {
            drawerState.isOpen -> coroutineScope.launch { drawerState.close() }
            activeModule != WholesalerModule.DASHBOARD -> activeModuleId = WholesalerModule.DASHBOARD.id
            else -> onSwitchSystem()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("wh_shell_root")
    ) {
        val isExpanded = maxWidth >= 960.dp
        val isMedium = maxWidth >= 600.dp && !isExpanded

        val mainContent: @Composable () -> Unit = {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    WholesalerTopBar(
                        activeModule = activeModule,
                        incomingOrdersCount = summary.incomingOrdersCount,
                        preparingOrdersCount = summary.preparingOrdersCount,
                        showMenuButton = !isExpanded,
                        onOpenMenu = { coroutineScope.launch { drawerState.open() } },
                        onOpenOrders = { navigateTo(WholesalerModule.ORDERS) },
                        onOpenControlSheet = { showControlSheet = true }
                    )
                },
                bottomBar = {
                    if (!isExpanded && !isMedium) {
                        WholesalerBottomBar(
                            activeModule = activeModule,
                            onSelectModule = navigateTo,
                            onOpenMore = { coroutineScope.launch { drawerState.open() } }
                        )
                    }
                }
            ) { innerPadding ->
                AnimatedContent(
                    targetState = activeModule,
                    transitionSpec = {
                        fadeIn(tween(PharmaMotion.FAST_MS)) togetherWith
                            fadeOut(tween(PharmaMotion.FAST_MS))
                    },
                    label = "wh_module_content",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) { mod ->
                    when (mod) {
                        WholesalerModule.DASHBOARD -> WholesalerDashboardScreen(
                            state = state,
                            feedbackBanner = feedbackBanner,
                            onDismissBanner = { feedbackBanner = null },
                            onDispatch = dispatchWithFeedback,
                            onNavigate = navigateTo
                        )
                        WholesalerModule.PRODUCTS_STOCK -> WholesalerProductsStockScreen(
                            state = state,
                            feedbackBanner = feedbackBanner,
                            onDismissBanner = { feedbackBanner = null }
                        )
                        WholesalerModule.ORDERS -> WholesalerOrdersScreen(
                            state = state,
                            feedbackBanner = feedbackBanner,
                            onDismissBanner = { feedbackBanner = null },
                            onDispatch = dispatchWithFeedback
                        )
                        WholesalerModule.CUSTOMERS -> WholesalerCustomersScreen(state = state)
                        WholesalerModule.INVOICES -> WholesalerInvoicesScreen(state = state)
                    }
                }
            }
        }

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                WholesalerSidebar(
                    activeModule = activeModule,
                    incomingOrdersCount = summary.incomingOrdersCount,
                    onSelectModule = navigateTo,
                    onSwitchSystem = onSwitchSystem,
                    switchTestTag = "wh_sidebar_switch_system",
                    modifier = Modifier
                        .width(268.dp)
                        .fillMaxHeight()
                        .testTag("wh_expanded_sidebar")
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    mainContent()
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier
                            .width(292.dp)
                            .testTag("wh_navigation_drawer")
                    ) {
                        WholesalerSidebar(
                            activeModule = activeModule,
                            incomingOrdersCount = summary.incomingOrdersCount,
                            onSelectModule = navigateTo,
                            onSwitchSystem = {
                                coroutineScope.launch { drawerState.close() }
                                onSwitchSystem()
                            },
                            switchTestTag = "wh_drawer_switch_system",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            ) {
                if (isMedium) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        WholesalerMediumRail(
                            activeModule = activeModule,
                            onSelectModule = navigateTo,
                            onOpenDrawer = { coroutineScope.launch { drawerState.open() } },
                            modifier = Modifier
                                .fillMaxHeight()
                                .testTag("wh_medium_rail")
                        )
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            mainContent()
                        }
                    }
                } else {
                    mainContent()
                }
            }
        }
    }

    if (showControlSheet) {
        WholesalerControlSheet(
            wholesalerName = state.wholesalerName,
            themePreference = themePreference,
            onSelectTheme = onSelectTheme,
            motionPreference = motionPreference,
            onSelectMotionPreference = onSelectMotionPreference,
            onSwitchSystem = {
                showControlSheet = false
                onSwitchSystem()
            },
            onResetWholesalerDemo = {
                dispatchWithFeedback(WholesalerAction.ResetDemo("wh_reset_${System.nanoTime()}"))
                showControlSheet = false
            },
            onDismiss = { showControlSheet = false }
        )
    }
}

@Composable
private fun WholesalerTopBar(
    activeModule: WholesalerModule,
    incomingOrdersCount: Int,
    preparingOrdersCount: Int,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenControlSheet: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    Surface(
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wh_top_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showMenuButton) {
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.testTag("wh_menu_button")
                ) {
                    Icon(Icons.Filled.Menu, contentDescription = "فتح قائمة المذخر")
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Warehouse,
                        contentDescription = null,
                        tint = scheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = activeModule.shortTitleAr,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "نظام إدارة المذاخر • B2B",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Wholesale operational status chip (NO retail shift cashbox chip!)
            Surface(
                onClick = onOpenOrders,
                shape = PharmaTheme.shapes.small,
                color = scheme.tertiaryContainer,
                contentColor = scheme.onTertiaryContainer,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("wh_status_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$incomingOrdersCount وارد • $preparingOrdersCount قيد التجهيز",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            DemoDataIndicator(
                label = "DEMO",
                onClick = onOpenControlSheet,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("wh_demo_badge")
            )
        }
    }
}

@Composable
private fun WholesalerSidebar(
    activeModule: WholesalerModule,
    incomingOrdersCount: Int,
    onSelectModule: (WholesalerModule) -> Unit,
    onSwitchSystem: () -> Unit,
    switchTestTag: String,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val grouped = remember { WholesalerModule.grouped() }

    Surface(
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(PharmaTheme.shapes.small)
                        .background(scheme.tertiaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Warehouse,
                        contentDescription = "شعار نظام المذاخر",
                        tint = scheme.tertiary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "نظام المذاخر",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "التوزيع الدوائي بالجملة",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = extended.divider)

            grouped.forEach { (group, items) ->
                Text(
                    text = group.labelAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
                items.forEach { item ->
                    val selected = activeModule == item
                    val badge = if (item == WholesalerModule.ORDERS && incomingOrdersCount > 0) {
                        incomingOrdersCount.toString()
                    } else null

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) scheme.tertiaryContainer else extended.cardSurface)
                            .clickable { onSelectModule(item) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag(item.testTag),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.titleAr,
                            tint = if (selected) scheme.onTertiaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = item.shortTitleAr,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) scheme.onTertiaryContainer else scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (badge != null) {
                            Surface(
                                shape = PharmaTheme.shapes.extraSmall,
                                color = scheme.tertiary,
                                contentColor = scheme.onTertiary
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f, fill = true))
            HorizontalDivider(color = extended.divider)

            OutlinedButton(
                onClick = onSwitchSystem,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag(switchTestTag)
            ) {
                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تبديل النظام", maxLines = 1)
            }
        }
    }
}

@Composable
private fun WholesalerMediumRail(
    activeModule: WholesalerModule,
    onSelectModule: (WholesalerModule) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        containerColor = PharmaTheme.extendedColors.cardSurface,
        modifier = modifier.windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        IconButton(onClick = onOpenDrawer) {
            Icon(Icons.Filled.Menu, contentDescription = "فتح قائمة المذخر")
        }
        Spacer(Modifier.height(8.dp))
        WholesalerModule.navigationOrder.forEach { item ->
            NavigationRailItem(
                selected = activeModule == item,
                onClick = { onSelectModule(item) },
                icon = { Icon(item.icon, contentDescription = item.shortTitleAr) },
                label = { Text(item.shortTitleAr, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(item.testTag)
            )
        }
    }
}

@Composable
private fun WholesalerBottomBar(
    activeModule: WholesalerModule,
    onSelectModule: (WholesalerModule) -> Unit,
    onOpenMore: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    NavigationBar(
        containerColor = PharmaTheme.extendedColors.cardSurface,
        modifier = Modifier.testTag("wh_bottom_bar")
    ) {
        WholesalerModule.compactPrimaryDestinations.forEach { item ->
            val selected = activeModule == item
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectModule(item) },
                icon = { Icon(item.icon, contentDescription = item.shortTitleAr) },
                label = { Text(item.shortTitleAr, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = scheme.onTertiaryContainer,
                    selectedTextColor = scheme.tertiary,
                    indicatorColor = scheme.tertiaryContainer
                ),
                modifier = Modifier.testTag(item.testTag)
            )
        }
        NavigationBarItem(
            selected = activeModule !in WholesalerModule.compactPrimaryDestinations,
            onClick = onOpenMore,
            icon = { Icon(Icons.Filled.MoreHoriz, contentDescription = "المزيد") },
            label = { Text("المزيد", maxLines = 1) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = scheme.onTertiaryContainer,
                selectedTextColor = scheme.tertiary,
                indicatorColor = scheme.tertiaryContainer
            ),
            modifier = Modifier.testTag("wh_nav_more")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WholesalerControlSheet(
    wholesalerName: String,
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    motionPreference: MotionPreference,
    onSelectMotionPreference: (MotionPreference) -> Unit,
    onSwitchSystem: () -> Unit,
    onResetWholesalerDemo: () -> Unit,
    onDismiss: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = PharmaTheme.shapes.extraLarge,
        containerColor = extended.elevatedSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag("wh_control_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "إعدادات المذخر والمحاكاة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = wholesalerName,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            PharmaInlineBanner(
                message = "إعادة الضبط هنا تؤثر على بيانات المذخر فقط ولا تمسّ بيانات أو سلة نظام الصيدليات.",
                tone = BusinessStatusTone.INFO
            )

            HorizontalDivider(color = extended.divider)

            Text("المظهر", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(ThemePreference.SYSTEM, "تلقائي", Icons.Outlined.BrightnessAuto),
                    Triple(ThemePreference.LIGHT, "فاتح", Icons.Outlined.LightMode),
                    Triple(ThemePreference.DARK, "داكن", Icons.Outlined.DarkMode)
                ).forEach { (pref, label, iconVec) ->
                    val selected = themePreference == pref
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectTheme(pref) },
                        leadingIcon = { Icon(iconVec, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scheme.tertiaryContainer,
                            selectedLabelColor = scheme.onTertiaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    )
                }
            }

            Text("الحركة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(MotionPreference.AUTO, "تلقائي", Icons.Outlined.AutoAwesome),
                    Triple(MotionPreference.REDUCED, "مخففة", Icons.Outlined.Bolt)
                ).forEach { (pref, label, iconVec) ->
                    val selected = motionPreference == pref
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMotionPreference(pref) },
                        leadingIcon = { Icon(iconVec, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scheme.tertiaryContainer,
                            selectedLabelColor = scheme.onTertiaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    )
                }
            }

            HorizontalDivider(color = extended.divider)

            OutlinedButton(
                onClick = onSwitchSystem,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("wh_control_sheet_switch_system")
            ) {
                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("العودة إلى بوابة النظامين")
            }

            OutlinedButton(
                onClick = onResetWholesalerDemo,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("wh_control_sheet_reset_button")
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إعادة ضبط بيانات المذخر فقط")
            }
        }
    }
}

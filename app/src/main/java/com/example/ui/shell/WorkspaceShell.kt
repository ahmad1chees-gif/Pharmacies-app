package com.example.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.di.AppContainer
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.action.SimulationAction
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimulationSelectors
import com.example.simulation.model.SimPurchaseOrderStatus
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.DemoDataIndicator
import com.example.ui.components.PharmaCountPill
import com.example.simulation.engine.SimDocumentType
import com.example.simulation.engine.SimulationR4Selectors
import com.example.ui.modules.admin.AdminWorkspaceScreen
import com.example.ui.modules.analytics.AnalyticsWorkspaceScreen
import com.example.ui.modules.digitaloffice.DigitalOfficeWorkspaceScreen
import com.example.ui.modules.finance.FinanceWorkspaceScreen
import com.example.ui.modules.inventory.InventoryWorkspaceScreen
import com.example.ui.modules.medicines.MedicinesWorkspaceScreen
import com.example.ui.modules.pos.PosWorkspaceScreen
import com.example.ui.modules.prescriptions.PrescriptionsWorkspaceScreen
import com.example.ui.modules.purchasing.PurchasingWorkspaceScreen
import com.example.ui.modules.staffshifts.StaffShiftsWorkspaceScreen
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceGroup
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequest
import com.example.ui.navigation.WorkspaceNavRequestSaver
import kotlinx.coroutines.launch

/**
 * Unified ERP-style WorkspaceShell for Pharmaceutical Ecosystem (Phase R2).
 *
 * Single source of truth: [AppContainer.simulationStore].
 * Responsive navigation across:
 * - Compact (< 600.dp): ModalNavigationDrawer (all 10 modules) + bottom NavigationBar (4 core + All)
 * - Medium (600..839.dp): ModalNavigationDrawer + RTL NavigationRail (6 core + All)
 * - Expanded (>= 840.dp): Persistent collapsible RTL sidebar listing all 10 grouped modules
 */
@Composable
fun WorkspaceShell(
    appContainer: AppContainer,
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier,
    motionPreference: MotionPreference = MotionPreference.AUTO,
    onSelectMotionPreference: (MotionPreference) -> Unit = {},
    onSwitchSystem: (() -> Unit)? = null
) {
    val store = appContainer.simulationStore
    val simState by store.state.collectAsStateWithLifecycle()

    val alerts = remember(simState) { SimulationSelectors.activeAlerts(simState) }
    val cartTotals = remember(simState) { SimulationSelectors.cartTotals(simState) }
    val openPosCount = remember(simState) {
        simState.purchaseOrders.count {
            it.status == SimPurchaseOrderStatus.ORDERED || it.status == SimPurchaseOrderStatus.PARTIALLY_RECEIVED
        }
    }
    val activeShift = remember(simState) { simState.shifts.firstOrNull { it.id == simState.activeShiftId } }
    val shiftExpectedCash = remember(simState, activeShift) {
        activeShift?.let { SimulationSelectors.shiftExpectedCashIqd(simState, it.id) } ?: 0
    }

    var selectedModuleId by rememberSaveable { mutableStateOf(WorkspaceModule.ADMIN.id) }
    val currentModule = remember(selectedModuleId) { WorkspaceModule.fromId(selectedModuleId) }

    val stringListSaver = remember {
        listSaver<List<String>, String>(save = { it }, restore = { it })
    }
    val stringMapSaver = remember {
        listSaver<Map<String, String>, String>(
            save = { map -> map.entries.flatMap { listOf(it.key, it.value) } },
            restore = { flat -> flat.chunked(2).mapNotNull { if (it.size == 2) it[0] to it[1] else null }.toMap() }
        )
    }

    var moduleBackStack by rememberSaveable(stateSaver = stringListSaver) { mutableStateOf(emptyList()) }
    var invoiceCustomerRefs by rememberSaveable(stateSaver = stringMapSaver) { mutableStateOf(emptyMap()) }
    var navRequestSeq by rememberSaveable { mutableLongStateOf(0L) }
    var pendingNavRequest by rememberSaveable(stateSaver = WorkspaceNavRequestSaver) {
        mutableStateOf(null)
    }

    val saveableStateHolder = rememberSaveableStateHolder()

    var sidebarExpanded by rememberSaveable { mutableStateOf(true) }
    var posSidebarAutoCollapsedOnce by rememberSaveable { mutableStateOf(false) }
    var sidebarManuallyToggled by rememberSaveable { mutableStateOf(false) }
    var showSearchSheet by rememberSaveable { mutableStateOf(false) }
    var showAlertsSheet by rememberSaveable { mutableStateOf(false) }
    var showControlSheet by rememberSaveable { mutableStateOf(false) }
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(store) {
        val silentCartActions = setOf("AddToCart", "UpdateCartQuantity", "RemoveFromCart", "SetCartDiscount")
        store.events.collect { event ->
            if (event.actionName !in silentCartActions) {
                showReplacingSnackbar(snackbarHostState, event.summaryAr)
            }
        }
    }

    val switchToModule: (WorkspaceModule, Boolean) -> Unit = { target, clearPendingRequest ->
        if (clearPendingRequest) {
            pendingNavRequest = null
        }
        if (target.id != selectedModuleId) {
            val updatedStack = if (moduleBackStack.lastOrNull() == selectedModuleId) {
                moduleBackStack
            } else {
                moduleBackStack + selectedModuleId
            }
            moduleBackStack = updatedStack.takeLast(12)
            selectedModuleId = target.id
        }
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }
    }

    val navigateTo: (WorkspaceModule) -> Unit = { target ->
        switchToModule(target, true)
    }

    val navigateWithEntity: (WorkspaceModule, String?, WorkspaceEntityType?, String?, WorkspaceModule?) -> Unit =
        { target, entityId, entityType, tabHint, sourceModule ->
            if (!entityId.isNullOrBlank()) {
                val nextSeq = navRequestSeq + 1L
                navRequestSeq = nextSeq
                pendingNavRequest = WorkspaceNavRequest(
                    requestId = nextSeq,
                    module = target,
                    entityId = entityId,
                    entityType = entityType,
                    tabHint = tabHint,
                    sourceModule = sourceModule
                )
                switchToModule(target, false)
            } else {
                switchToModule(target, true)
            }
        }

    val navigateWithOrigin: (WorkspaceModule, WorkspaceModule, String?) -> Unit =
        { target, sourceModule, tabHint ->
            val nextSeq = navRequestSeq + 1L
            navRequestSeq = nextSeq
            pendingNavRequest = WorkspaceNavRequest(
                requestId = nextSeq,
                module = target,
                entityId = null,
                entityType = null,
                tabHint = tabHint,
                sourceModule = sourceModule.takeIf { it != target }
            )
            switchToModule(target, false)
        }

    val returnToSource: (WorkspaceModule) -> Unit = { source ->
        pendingNavRequest = null
        val sourceIdx = moduleBackStack.lastIndexOf(source.id)
        if (sourceIdx >= 0) {
            moduleBackStack = moduleBackStack.take(sourceIdx)
            selectedModuleId = source.id
        } else if (source.id != selectedModuleId) {
            selectedModuleId = source.id
        }
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }
    }

    val consumeNavRequest: (Long) -> Unit = { consumedId ->
        if (pendingNavRequest?.requestId == consumedId) {
            pendingNavRequest = null
        }
    }

    // Back respects drawer -> module backstack -> ADMIN dashboard (detail & secondary tabs handled inside modules)
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerState.isOpen && (moduleBackStack.isNotEmpty() || currentModule != WorkspaceModule.ADMIN)) {
        if (moduleBackStack.isNotEmpty()) {
            selectedModuleId = moduleBackStack.last()
            moduleBackStack = moduleBackStack.dropLast(1)
        } else {
            selectedModuleId = WorkspaceModule.ADMIN.id
        }
    }

    val badgeCountFor: (WorkspaceModule) -> Int = { module ->
        when (module) {
            WorkspaceModule.ADMIN -> alerts.size
            WorkspaceModule.POS -> cartTotals.itemCount
            WorkspaceModule.PURCHASING -> openPosCount
            WorkspaceModule.PRESCRIPTIONS -> SimulationR4Selectors.prescriptionStats(simState).pendingActionCount
            else -> 0
        }
    }

    val reviewAlert: (String) -> Unit = { alertId ->
        store.dispatch(
            SimulationAction.ReviewAlert(
                eventId = "ui_review_${alertId}_${System.nanoTime()}",
                alertId = alertId
            )
        )
    }

    val unreviewAlert: (String) -> Unit = { alertId ->
        store.dispatch(
            SimulationAction.UnreviewAlert(
                eventId = "ui_unreview_${alertId}_${System.nanoTime()}",
                alertId = alertId
            )
        )
    }

    val dispatchAction: (SimulationAction) -> com.example.simulation.model.SimActionResult = { action ->
        store.dispatch(action)
    }

    val openEntityTarget: (WorkspaceModule, String?, WorkspaceEntityType?, Boolean) -> Unit =
        { target, entityId, entityType, isAlert ->
            when (val resolution = resolveEntityNavigation(simState, currentModule, target, entityId, entityType, isAlert)) {
                is EntityNavigationResolution.OpenEntity -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    navigateWithEntity(
                        resolution.target,
                        resolution.entityId,
                        resolution.entityType,
                        null,
                        resolution.sourceModule
                    )
                }
                is EntityNavigationResolution.OpenModuleWithMessage -> {
                    scope.launch {
                        showReplacingSnackbar(snackbarHostState, resolution.messageAr)
                    }
                    navigateTo(resolution.target)
                }
                is EntityNavigationResolution.OpenModuleOnly -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    navigateTo(resolution.target)
                }
            }
        }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("workspace_shell_root")
    ) {
        val isExpanded = maxWidth >= 840.dp
        val isMedium = maxWidth in 600.dp..839.dp
        val isCompact = maxWidth < 600.dp

        LaunchedEffect(currentModule, isExpanded) {
            if (currentModule == WorkspaceModule.POS &&
                isExpanded &&
                !posSidebarAutoCollapsedOnce &&
                !sidebarManuallyToggled
            ) {
                sidebarExpanded = false
                posSidebarAutoCollapsedOnce = true
            }
        }

        val mainContentPane: @Composable (Modifier) -> Unit = { paneMod ->
            Box(
                modifier = paneMod
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = currentModule,
                    transitionSpec = {
                        fadeIn(tween(PharmaMotion.STANDARD_MS)) togetherWith
                            fadeOut(tween(PharmaMotion.FAST_MS))
                    },
                    label = "workspace_module_transition"
                ) { activeModule ->
                    saveableStateHolder.SaveableStateProvider(key = activeModule.id) {
                        val activeRequest = pendingNavRequest?.takeIf { it.module == activeModule }
                        when (activeModule) {
                            WorkspaceModule.ADMIN -> AdminWorkspaceScreen(
                                state = simState,
                                onOpenModule = navigateTo,
                                onReviewAlert = reviewAlert,
                                onUnreviewAlert = unreviewAlert,
                                onRequestResetDemo = { showResetConfirm = true },
                                showShiftBadge = isCompact,
                                onOpenAlertTarget = { target, refId ->
                                    openEntityTarget(target, refId, inferAlertEntityType(refId), true)
                                },
                                onDispatch = dispatchAction
                            )
                            WorkspaceModule.MEDICINES -> MedicinesWorkspaceScreen(
                                state = simState,
                                onDispatch = dispatchAction,
                                onOpenInventory = { navigateTo(WorkspaceModule.INVENTORY) },
                                onQuickAddToPos = { medId ->
                                    val res = dispatchAction(
                                        SimulationAction.AddToCart("ui_med_to_pos_${medId}_${System.nanoTime()}", medId, 1)
                                    )
                                    if (res is com.example.simulation.model.SimActionResult.Accepted) {
                                        navigateTo(WorkspaceModule.POS)
                                    }
                                },
                                navRequest = activeRequest,
                                onConsumeNavRequest = consumeNavRequest,
                                onOpenInventoryForMedicine = { medId ->
                                    navigateWithEntity(
                                        WorkspaceModule.INVENTORY,
                                        medId,
                                        WorkspaceEntityType.MEDICINE,
                                        null,
                                        WorkspaceModule.MEDICINES
                                    )
                                },
                                onOpenPosForMedicine = { medId ->
                                    navigateWithEntity(
                                        WorkspaceModule.POS,
                                        medId,
                                        WorkspaceEntityType.MEDICINE,
                                        null,
                                        WorkspaceModule.MEDICINES
                                    )
                                },
                                onReturnToModule = returnToSource
                            )
                            WorkspaceModule.INVENTORY -> InventoryWorkspaceScreen(
                                state = simState,
                                onDispatch = dispatchAction,
                                navRequest = activeRequest,
                                onConsumeNavRequest = consumeNavRequest,
                                onOpenMedicine = { medId ->
                                    navigateWithEntity(
                                        WorkspaceModule.MEDICINES,
                                        medId,
                                        WorkspaceEntityType.MEDICINE,
                                        null,
                                        WorkspaceModule.INVENTORY
                                    )
                                },
                                onOpenPosForMedicine = { medId ->
                                    navigateWithEntity(
                                        WorkspaceModule.POS,
                                        medId,
                                        WorkspaceEntityType.MEDICINE,
                                        null,
                                        WorkspaceModule.INVENTORY
                                    )
                                },
                                onReturnToModule = returnToSource
                            )
                            WorkspaceModule.POS -> PosWorkspaceScreen(
                                state = simState,
                                onDispatch = dispatchAction,
                                invoiceCustomerRefs = invoiceCustomerRefs,
                                onAssignInvoiceCustomer = { invId, name ->
                                    invoiceCustomerRefs = invoiceCustomerRefs + (invId to name)
                                },
                                navRequest = activeRequest,
                                onConsumeNavRequest = consumeNavRequest,
                                onOpenMedicine = { medId ->
                                    navigateWithEntity(
                                        WorkspaceModule.MEDICINES,
                                        medId,
                                        WorkspaceEntityType.MEDICINE,
                                        null,
                                        WorkspaceModule.POS
                                    )
                                },
                                onOpenInventoryForMedicine = { medId ->
                                    navigateWithEntity(
                                        WorkspaceModule.INVENTORY,
                                        medId,
                                        WorkspaceEntityType.MEDICINE,
                                        null,
                                        WorkspaceModule.POS
                                    )
                                },
                                onOpenInventoryBatch = { batchId ->
                                    navigateWithEntity(
                                        WorkspaceModule.INVENTORY,
                                        batchId,
                                        WorkspaceEntityType.BATCH,
                                        null,
                                        WorkspaceModule.POS
                                    )
                                },
                                onOpenPrescriptions = { navigateTo(WorkspaceModule.PRESCRIPTIONS) },
                                onOpenShifts = { navigateTo(WorkspaceModule.STAFF_SHIFTS) },
                                onReturnToModule = returnToSource
                            )
                            WorkspaceModule.PURCHASING -> PurchasingWorkspaceScreen(
                                state = simState,
                                onDispatch = dispatchAction,
                                onOpenInventory = { navigateTo(WorkspaceModule.INVENTORY) },
                                navRequest = activeRequest,
                                onConsumeNavRequest = consumeNavRequest,
                                onOpenInventoryBatch = { batchId ->
                                    navigateWithEntity(
                                        WorkspaceModule.INVENTORY,
                                        batchId,
                                        WorkspaceEntityType.BATCH,
                                        null,
                                        WorkspaceModule.PURCHASING
                                    )
                                },
                                onReturnToModule = returnToSource
                            )
                            WorkspaceModule.PRESCRIPTIONS -> PrescriptionsWorkspaceScreen(
                                state = simState,
                                onDispatch = dispatchAction,
                                onOpenPosWithCart = {
                                    navigateWithOrigin(
                                        WorkspaceModule.POS,
                                        WorkspaceModule.PRESCRIPTIONS,
                                        "SELL"
                                    )
                                },
                                navRequest = activeRequest,
                                onConsumeNavRequest = consumeNavRequest,
                                onReturnToModule = returnToSource
                            )
                            WorkspaceModule.FINANCE -> FinanceWorkspaceScreen(
                                state = simState,
                                onDispatch = dispatchAction,
                                navRequest = activeRequest,
                                onConsumeNavRequest = consumeNavRequest,
                                onReturnToModule = returnToSource
                            )
                            WorkspaceModule.STAFF_SHIFTS -> StaffShiftsWorkspaceScreen(
                                state = simState,
                                onDispatch = dispatchAction,
                                navRequest = activeRequest,
                                onConsumeNavRequest = consumeNavRequest,
                                onReturnToModule = returnToSource
                            )
                            WorkspaceModule.DIGITAL_OFFICE -> DigitalOfficeWorkspaceScreen(
                                state = simState,
                                onDispatch = dispatchAction,
                                onOpenModule = navigateTo,
                                navRequest = activeRequest,
                                onConsumeNavRequest = consumeNavRequest,
                                onOpenSourceEntity = { modId, sourceEntityId, docType ->
                                    val targetModule = WorkspaceModule.fromId(modId)
                                    val entityType = when (docType) {
                                        SimDocumentType.PURCHASE_ORDER -> WorkspaceEntityType.PURCHASE_ORDER
                                        SimDocumentType.GOODS_RECEIPT -> WorkspaceEntityType.GOODS_RECEIPT
                                        SimDocumentType.SALE_INVOICE -> WorkspaceEntityType.INVOICE
                                        SimDocumentType.SALE_RETURN -> WorkspaceEntityType.SALE_RETURN
                                        SimDocumentType.SHIFT_REPORT -> WorkspaceEntityType.SHIFT
                                        SimDocumentType.PRESCRIPTION -> WorkspaceEntityType.PRESCRIPTION
                                        SimDocumentType.DEMO_EXPENSE -> WorkspaceEntityType.EXPENSE
                                        SimDocumentType.OFFICE_NOTE -> WorkspaceEntityType.OFFICE_NOTE
                                    }
                                    openEntityTarget(targetModule, sourceEntityId, entityType, false)
                                },
                                onReturnToModule = returnToSource
                            )
                            WorkspaceModule.ANALYTICS -> AnalyticsWorkspaceScreen(
                                state = simState,
                                onOpenModule = navigateTo
                            )
                        }
                    }
                }
            }
        }

        val shellScaffold: @Composable () -> Unit = {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    WorkspaceTopUtilityBar(
                        currentModule = currentModule,
                        isExpanded = isExpanded,
                        showShiftChip = !isCompact,
                        hasActiveShift = activeShift != null,
                        activeShiftLabel = activeShift?.let {
                            "${it.labelAr} • ${SimulationCalculators.formatIqd(shiftExpectedCash)}"
                        } ?: "لا توجد وردية مفتوحة",
                        alertCount = alerts.size,
                        onLeadingAction = {
                            if (isExpanded) {
                                sidebarExpanded = !sidebarExpanded
                                sidebarManuallyToggled = true
                            } else {
                                scope.launch { drawerState.open() }
                            }
                        },
                        onOpenSearch = { showSearchSheet = true },
                        onOpenAlerts = { showAlertsSheet = true },
                        onOpenShifts = { navigateTo(WorkspaceModule.STAFF_SHIFTS) },
                        onOpenDemoControls = { showControlSheet = true }
                    )
                },
                bottomBar = {
                    if (isCompact) {
                        WorkspaceBottomBar(
                            currentModule = currentModule,
                            badgeCountFor = badgeCountFor,
                            onSelectModule = navigateTo,
                            onOpenAllModules = { scope.launch { drawerState.open() } }
                        )
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isExpanded) {
                        WorkspaceSidebar(
                            currentModule = currentModule,
                            expanded = sidebarExpanded,
                            badgeCountFor = badgeCountFor,
                            onSelectModule = navigateTo,
                            onSwitchSystem = onSwitchSystem
                        )
                        VerticalDivider(color = PharmaTheme.extendedColors.divider)
                    } else if (isMedium) {
                        WorkspaceMediumRail(
                            currentModule = currentModule,
                            badgeCountFor = badgeCountFor,
                            onSelectModule = navigateTo,
                            onOpenAllModules = { scope.launch { drawerState.open() } }
                        )
                        VerticalDivider(color = PharmaTheme.extendedColors.divider)
                    }
                    mainContentPane(Modifier.weight(1f))
                }
            }
        }

        if (isExpanded) {
            shellScaffold()
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = PharmaTheme.extendedColors.cardSurface,
                        modifier = Modifier
                            .width(292.dp)
                            .testTag("ws_navigation_drawer")
                    ) {
                        DrawerModuleList(
                            currentModule = currentModule,
                            badgeCountFor = badgeCountFor,
                            onSelectModule = navigateTo,
                            onSwitchSystem = onSwitchSystem?.let { switchFn ->
                                {
                                    scope.launch { drawerState.close() }
                                    switchFn()
                                }
                            }
                        )
                    }
                }
            ) {
                shellScaffold()
            }
        }
    }

    if (showSearchSheet) {
        GlobalSearchSheet(
            state = simState,
            onSelectModule = { target ->
                snackbarHostState.currentSnackbarData?.dismiss()
                navigateTo(target)
            },
            onDismiss = { showSearchSheet = false },
            onSelectResult = { target, entityId, entityType ->
                openEntityTarget(target, entityId, entityType, false)
            }
        )
    }

    if (showAlertsSheet) {
        NotificationsPanelSheet(
            alerts = alerts,
            onReviewAlert = reviewAlert,
            onOpenModule = { target ->
                snackbarHostState.currentSnackbarData?.dismiss()
                navigateTo(target)
            },
            onDismiss = { showAlertsSheet = false },
            onOpenAlertTarget = { target, refId ->
                openEntityTarget(target, refId, inferAlertEntityType(refId), true)
            }
        )
    }

    if (showControlSheet) {
        SimulationControlSheet(
            themePreference = themePreference,
            onSelectTheme = onSelectTheme,
            onRequestResetDemo = { showResetConfirm = true },
            onDismiss = { showControlSheet = false },
            motionPreference = motionPreference,
            onSelectMotionPreference = onSelectMotionPreference,
            onSwitchSystem = onSwitchSystem
        )
    }

    if (showResetConfirm) {
        ConfirmationDialog(
            title = "إعادة ضبط بيانات المحاكاة؟",
            message = "سيتم مسح جميع التغييرات التجريبية الحالية في الجلسة واستعادة الحالة الافتراضية المبدئية للمحاكاة. لا تتأثر تفضيلات المظهر.",
            confirmLabel = "إعادة الضبط",
            isDestructive = true,
            onConfirm = {
                showResetConfirm = false
                store.resetDemo("ui_reset_${System.nanoTime()}")
                invoiceCustomerRefs = emptyMap()
                moduleBackStack = emptyList()
                pendingNavRequest = null
                selectedModuleId = WorkspaceModule.ADMIN.id
            },
            onDismiss = { showResetConfirm = false },
            confirmTestTag = "ws_reset_confirm_button",
            dismissTestTag = "ws_reset_cancel_button"
        )
    }
}

internal fun inferAlertEntityType(refId: String?): WorkspaceEntityType? = when {
    refId.isNullOrBlank() -> null
    refId.startsWith("bat_") -> WorkspaceEntityType.BATCH
    refId.startsWith("po_") -> WorkspaceEntityType.PURCHASE_ORDER
    refId.startsWith("grn_") -> WorkspaceEntityType.GOODS_RECEIPT
    refId.startsWith("ret_") -> WorkspaceEntityType.SALE_RETURN
    refId.startsWith("med_") -> WorkspaceEntityType.MEDICINE
    refId.startsWith("inv_") -> WorkspaceEntityType.INVOICE
    refId.startsWith("sup_") -> WorkspaceEntityType.SUPPLIER
    refId.startsWith("rx_") -> WorkspaceEntityType.PRESCRIPTION
    refId.startsWith("shf_") || refId.startsWith("shift_") -> WorkspaceEntityType.SHIFT
    else -> null
}

internal fun entityExistsInState(
    state: com.example.simulation.model.SimulationState,
    entityType: WorkspaceEntityType?,
    entityId: String?
): Boolean {
    if (entityType == null || entityId.isNullOrBlank()) return false
    return when (entityType) {
        WorkspaceEntityType.MEDICINE -> state.medicines.any { it.id == entityId }
        WorkspaceEntityType.BATCH -> state.batches.any { it.id == entityId }
        WorkspaceEntityType.PURCHASE_ORDER -> state.purchaseOrders.any { it.id == entityId }
        WorkspaceEntityType.SUPPLIER -> state.suppliers.any { it.id == entityId }
        WorkspaceEntityType.GOODS_RECEIPT -> state.goodsReceipts.any { it.id == entityId }
        WorkspaceEntityType.INVOICE -> state.invoices.any { it.id == entityId }
        WorkspaceEntityType.SALE_RETURN -> state.saleReturns.any { it.id == entityId }
        WorkspaceEntityType.PRESCRIPTION -> state.prescriptions.any { it.id == entityId }
        WorkspaceEntityType.EXPENSE -> state.demoExpenses.any { it.id == entityId }
        WorkspaceEntityType.SHIFT -> state.shifts.any { it.id == entityId }
        WorkspaceEntityType.OFFICE_NOTE -> state.officeNotes.any { it.id == entityId }
    }
}

internal fun isEntityTypeCompatibleWithModule(
    module: WorkspaceModule,
    entityType: WorkspaceEntityType
): Boolean = when (module) {
    WorkspaceModule.MEDICINES -> entityType == WorkspaceEntityType.MEDICINE
    WorkspaceModule.INVENTORY -> entityType == WorkspaceEntityType.BATCH ||
        entityType == WorkspaceEntityType.MEDICINE
    WorkspaceModule.POS -> entityType == WorkspaceEntityType.INVOICE ||
        entityType == WorkspaceEntityType.MEDICINE ||
        entityType == WorkspaceEntityType.SALE_RETURN
    WorkspaceModule.PURCHASING -> entityType == WorkspaceEntityType.PURCHASE_ORDER ||
        entityType == WorkspaceEntityType.GOODS_RECEIPT ||
        entityType == WorkspaceEntityType.SUPPLIER
    WorkspaceModule.PRESCRIPTIONS -> entityType == WorkspaceEntityType.PRESCRIPTION
    WorkspaceModule.FINANCE -> entityType == WorkspaceEntityType.EXPENSE
    WorkspaceModule.STAFF_SHIFTS -> entityType == WorkspaceEntityType.SHIFT
    WorkspaceModule.DIGITAL_OFFICE -> entityType == WorkspaceEntityType.OFFICE_NOTE
    WorkspaceModule.ADMIN,
    WorkspaceModule.ANALYTICS -> false
}

internal sealed interface EntityNavigationResolution {
    data class OpenEntity(
        val target: WorkspaceModule,
        val entityId: String,
        val entityType: WorkspaceEntityType,
        val sourceModule: WorkspaceModule?
    ) : EntityNavigationResolution

    data class OpenModuleWithMessage(
        val target: WorkspaceModule,
        val messageAr: String
    ) : EntityNavigationResolution

    data class OpenModuleOnly(
        val target: WorkspaceModule
    ) : EntityNavigationResolution
}

internal fun resolveEntityNavigation(
    state: com.example.simulation.model.SimulationState,
    currentModule: WorkspaceModule,
    target: WorkspaceModule,
    entityId: String?,
    entityType: WorkspaceEntityType?,
    isAlert: Boolean = false
): EntityNavigationResolution {
    val source = currentModule.takeIf { it != target }
    val isWiredModule = target == WorkspaceModule.MEDICINES ||
        target == WorkspaceModule.INVENTORY ||
        target == WorkspaceModule.POS ||
        target == WorkspaceModule.PURCHASING ||
        target == WorkspaceModule.PRESCRIPTIONS ||
        target == WorkspaceModule.DIGITAL_OFFICE
    val hasEntityId = !entityId.isNullOrBlank()
    return when {
        hasEntityId && entityType != null && !isEntityTypeCompatibleWithModule(target, entityType) -> {
            EntityNavigationResolution.OpenModuleWithMessage(
                target = target,
                messageAr = "تنبيه: نوع السجل ($entityId) غير متوافق مع قسم ${target.shortTitleAr}. تم فتح القسم دون تحميل سجل خاطئ."
            )
        }
        isAlert && (!hasEntityId || entityType == null) -> {
            EntityNavigationResolution.OpenModuleOnly(target = target)
        }
        !hasEntityId || entityType == null -> {
            EntityNavigationResolution.OpenModuleWithMessage(
                target = target,
                messageAr = "السجل المطلوب (${entityId.orEmpty().ifBlank { "غير محدد" }}) غير موجود حالياً."
            )
        }
        !entityExistsInState(state, entityType, entityId) -> {
            if (isWiredModule) {
                EntityNavigationResolution.OpenEntity(
                    target = target,
                    entityId = entityId,
                    entityType = entityType,
                    sourceModule = source
                )
            } else {
                EntityNavigationResolution.OpenModuleWithMessage(
                    target = target,
                    messageAr = "السجل المطلوب ($entityId) غير موجود حالياً."
                )
            }
        }
        else -> {
            EntityNavigationResolution.OpenEntity(
                target = target,
                entityId = entityId,
                entityType = entityType,
                sourceModule = source
            )
        }
    }
}

internal suspend fun showReplacingSnackbar(
    snackbarHostState: SnackbarHostState,
    message: String
) {
    snackbarHostState.currentSnackbarData?.dismiss()
    snackbarHostState.showSnackbar(message)
}

@Composable
private fun WorkspaceTopUtilityBar(
    currentModule: WorkspaceModule,
    isExpanded: Boolean,
    showShiftChip: Boolean,
    hasActiveShift: Boolean,
    activeShiftLabel: String,
    alertCount: Int,
    onLeadingAction: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenShifts: () -> Unit,
    onOpenDemoControls: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    Surface(
        color = extended.cardSurface,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ws_top_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onLeadingAction,
                    modifier = Modifier.testTag(if (isExpanded) "ws_sidebar_toggle" else "ws_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = if (isExpanded) "طي أو توسيع القائمة الجانبية" else "فتح قائمة الأقسام"
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp)
                ) {
                    Text(
                        text = "Pharmacy OS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentModule.shortTitleAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (showShiftChip) {
                    val shiftChipBg = if (hasActiveShift) {
                        extended.successContainer.copy(alpha = 0.75f)
                    } else {
                        extended.warningContainer.copy(alpha = 0.85f)
                    }
                    val shiftChipBorder = if (hasActiveShift) {
                        extended.success.copy(alpha = 0.22f)
                    } else {
                        extended.warning.copy(alpha = 0.35f)
                    }
                    val shiftDotColor = if (hasActiveShift) extended.success else extended.warning
                    val shiftTextColor = if (hasActiveShift) {
                        extended.onSuccessContainer
                    } else {
                        extended.onWarningContainer
                    }
                    Surface(
                        onClick = onOpenShifts,
                        shape = CircleShape,
                        color = shiftChipBg,
                        border = BorderStroke(1.dp, shiftChipBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .widthIn(max = if (isExpanded) 280.dp else 184.dp)
                            .padding(horizontal = 4.dp)
                            .testTag("ws_topbar_shift_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(shiftDotColor)
                            )
                            Text(
                                text = activeShiftLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = shiftTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("ws_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "البحث الشامل",
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onOpenAlerts,
                    modifier = Modifier.testTag("ws_alerts_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (alertCount > 0) {
                                Badge(
                                    containerColor = extended.critical,
                                    contentColor = scheme.onError
                                ) {
                                    Text(alertCount.toString(), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "التنبيهات",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                DemoDataIndicator(
                    label = if (isExpanded) "بيئة تجريبية" else "تجريبي",
                    onClick = onOpenDemoControls,
                    modifier = Modifier.testTag("ws_demo_badge")
                )
            }
            HorizontalDivider(color = extended.divider)
        }
    }
}

@Composable
private fun WorkspaceBottomBar(
    currentModule: WorkspaceModule,
    badgeCountFor: (WorkspaceModule) -> Int,
    onSelectModule: (WorkspaceModule) -> Unit,
    onOpenAllModules: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    Surface(color = extended.cardSurface, tonalElevation = 0.dp) {
        Column {
            HorizontalDivider(color = extended.divider)
            NavigationBar(
                containerColor = extended.cardSurface,
                tonalElevation = 0.dp,
                modifier = Modifier.testTag("ws_bottom_bar")
            ) {
                WorkspaceModule.compactPrimaryDestinations.forEach { module ->
                    val badgeCount = badgeCountFor(module)
                    NavigationBarItem(
                        selected = currentModule == module,
                        onClick = { onSelectModule(module) },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (badgeCount > 0) {
                                        Badge { Text(badgeCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = module.icon,
                                    contentDescription = module.titleAr,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        },
                        label = {
                            Text(
                                text = module.shortTitleAr,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = extended.successContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("ws_bar_${module.id}")
                    )
                }
                val hasHiddenActions = WorkspaceModule.entries.any { module ->
                    module !in WorkspaceModule.compactPrimaryDestinations && badgeCountFor(module) > 0
                }
                NavigationBarItem(
                    selected = currentModule !in WorkspaceModule.compactPrimaryDestinations,
                    onClick = onOpenAllModules,
                    icon = {
                        BadgedBox(
                            badge = {
                                if (hasHiddenActions) {
                                    Badge(modifier = Modifier.testTag("ws_bar_more_dot"))
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Apps, contentDescription = "كل الأقسام")
                        }
                    },
                    label = { Text("الأقسام", maxLines = 1) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = extended.successContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.testTag("ws_bar_more")
                )
            }
        }
    }
}

@Composable
private fun WorkspaceMediumRail(
    currentModule: WorkspaceModule,
    badgeCountFor: (WorkspaceModule) -> Int,
    onSelectModule: (WorkspaceModule) -> Unit,
    onOpenAllModules: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    NavigationRail(
        containerColor = extended.cardSurface,
        modifier = Modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .testTag("ws_medium_rail")
    ) {
        Spacer(Modifier.height(8.dp))
        WorkspaceModule.mediumRailDestinations.forEach { module ->
            val badgeCount = badgeCountFor(module)
            NavigationRailItem(
                selected = currentModule == module,
                onClick = { onSelectModule(module) },
                icon = {
                    BadgedBox(
                        badge = {
                            if (badgeCount > 0) {
                                Badge { Text(badgeCount.toString()) }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = module.icon,
                            contentDescription = module.titleAr,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                label = {
                    Text(
                        text = module.shortTitleAr,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = extended.successContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("ws_rail_${module.id}")
            )
        }
        Spacer(Modifier.height(8.dp))
        val hasHiddenActions = WorkspaceModule.entries.any { module ->
            module !in WorkspaceModule.mediumRailDestinations && badgeCountFor(module) > 0
        }
        NavigationRailItem(
            selected = currentModule !in WorkspaceModule.mediumRailDestinations,
            onClick = onOpenAllModules,
            icon = {
                BadgedBox(
                    badge = {
                        if (hasHiddenActions) {
                            Badge(modifier = Modifier.testTag("ws_rail_more_dot"))
                        }
                    }
                ) {
                    Icon(Icons.Filled.Apps, contentDescription = "كل الأقسام")
                }
            },
            label = { Text("الكل", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = extended.successContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier.testTag("ws_rail_more")
        )
    }
}

@Composable
private fun WorkspaceSidebar(
    currentModule: WorkspaceModule,
    expanded: Boolean,
    badgeCountFor: (WorkspaceModule) -> Int,
    onSelectModule: (WorkspaceModule) -> Unit,
    onSwitchSystem: (() -> Unit)? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val grouped = remember { WorkspaceModule.grouped() }

    Column(
        modifier = Modifier
            .width(if (expanded) 244.dp else 76.dp)
            .fillMaxHeight()
            .background(extended.cardSurface)
            .animateContentSize()
            .testTag("ws_expanded_sidebar")
    ) {
        // Brand identity header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (expanded) Arrangement.spacedBy(10.dp) else Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(PharmaTheme.shapes.small)
                    .background(scheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalPharmacy,
                    contentDescription = "شعار النظام",
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (expanded) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pharmacy OS",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "نظام التشغيل المتكامل للصيدلية",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        HorizontalDivider(color = extended.divider)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            WorkspaceGroup.entries.forEach { group ->
                val modules = grouped[group].orEmpty()
                if (expanded) {
                    Text(
                        text = group.labelAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                } else {
                    Spacer(Modifier.height(4.dp))
                }
                modules.forEach { module ->
                    SidebarNavItem(
                        module = module,
                        selected = currentModule == module,
                        expanded = expanded,
                        badgeCount = badgeCountFor(module),
                        onClick = { onSelectModule(module) }
                    )
                }
            }
        }
        if (onSwitchSystem != null) {
            HorizontalDivider(color = extended.divider)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                if (expanded) {
                    OutlinedButton(
                        onClick = onSwitchSystem,
                        shape = PharmaTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("ws_sidebar_switch_system")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SwapHoriz,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("تبديل النظام", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    IconButton(
                        onClick = onSwitchSystem,
                        modifier = Modifier.testTag("ws_sidebar_switch_system")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SwapHoriz,
                            contentDescription = "تبديل النظام",
                            tint = scheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerModuleList(
    currentModule: WorkspaceModule,
    badgeCountFor: (WorkspaceModule) -> Int,
    onSelectModule: (WorkspaceModule) -> Unit,
    onSwitchSystem: (() -> Unit)? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val grouped = remember { WorkspaceModule.grouped() }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(PharmaTheme.shapes.small)
                    .background(scheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalPharmacy,
                    contentDescription = "شعار النظام",
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Pharmacy OS", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = scheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("نظام التشغيل المتكامل للصيدلية", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        HorizontalDivider(color = extended.divider, modifier = Modifier.padding(vertical = 4.dp))

        WorkspaceGroup.entries.forEach { group ->
            Text(
                text = group.labelAr,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
            grouped[group].orEmpty().forEach { module ->
                SidebarNavItem(
                    module = module,
                    selected = currentModule == module,
                    expanded = true,
                    badgeCount = badgeCountFor(module),
                    onClick = { onSelectModule(module) }
                )
            }
        }
        if (onSwitchSystem != null) {
            HorizontalDivider(color = extended.divider, modifier = Modifier.padding(vertical = 6.dp))
            OutlinedButton(
                onClick = onSwitchSystem,
                shape = PharmaTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("ws_drawer_switch_system")
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapHoriz,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("تبديل النظام (البوابة)", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SidebarNavItem(
    module: WorkspaceModule,
    selected: Boolean,
    expanded: Boolean,
    badgeCount: Int,
    onClick: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()

    val bg by animateColorAsState(
        targetValue = when {
            selected -> extended.successContainer
            hovered -> extended.hoverSurface.copy(alpha = 0.7f)
            else -> Color.Transparent
        },
        animationSpec = tween(PharmaMotion.FAST_MS),
        label = "nav_item_bg"
    )
    val fg = if (selected) scheme.primary else scheme.onSurfaceVariant
    val border = if (selected) BorderStroke(1.dp, scheme.primary.copy(alpha = 0.18f)) else null

    Surface(
        shape = PharmaTheme.shapes.small,
        color = bg,
        border = border,
        tonalElevation = PharmaTheme.elevation.flat,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(PharmaTheme.shapes.small)
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .testTag(module.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 10.dp, start = if (selected && expanded) 0.dp else 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (expanded) Arrangement.spacedBy(10.dp) else Arrangement.Center
        ) {
            if (selected && expanded) {
                Box(
                    modifier = Modifier
                        .width(PharmaTheme.elevation.activeIndicatorWidth)
                        .height(22.dp)
                        .background(scheme.primary, PharmaTheme.shapes.extraSmall)
                )
            }
            Icon(
                imageVector = module.icon,
                contentDescription = module.titleAr,
                tint = fg,
                modifier = Modifier.size(20.dp)
            )
            if (expanded) {
                Text(
                    text = module.shortTitleAr,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (badgeCount > 0) {
                    PharmaCountPill(
                        text = badgeCount.toString(),
                        tone = if (selected) BusinessStatusTone.SUCCESS else null
                    )
                } else {
                    Text(
                        text = module.navOrderLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.textTertiary
                    )
                }
            }
        }
    }
}

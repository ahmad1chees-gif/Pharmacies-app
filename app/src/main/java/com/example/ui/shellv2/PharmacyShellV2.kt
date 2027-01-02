package com.example.ui.shellv2

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.di.AppContainer
import com.example.designsystem.theme.PharmaMotion
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.simulation.engine.SimDocumentType
import com.example.simulation.model.SimActionResult
import com.example.ui.components.ConfirmationDialog
import com.example.ui.modules.admin.DemoSessionSheet
import com.example.ui.shellv2.dashboard.ExecutiveDashboardV2
import com.example.ui.modules.analytics.AnalyticsWorkspaceScreen
import com.example.ui.modules.digitaloffice.DigitalOfficeWorkspaceScreen
import com.example.ui.modules.finance.FinanceWorkspaceScreen
import com.example.ui.modules.inventory.InventoryWorkspaceScreen
import com.example.ui.modules.medicines.MedicinesWorkspaceScreen
import com.example.ui.modules.pos.PosWorkspaceScreen
import com.example.ui.modules.prescriptions.PrescriptionsWorkspaceScreen
import com.example.ui.modules.purchasing.PurchasingWorkspaceScreen
import com.example.ui.modules.staffshifts.StaffShiftsWorkspaceScreen
import com.example.ui.navigation.WorkspaceEntityType
import com.example.ui.navigation.WorkspaceModule
import com.example.ui.navigation.WorkspaceNavRequestSaver
import com.example.ui.shell.EntityNavigationResolution
import com.example.ui.shell.GlobalSearchSheet
import com.example.ui.shell.NotificationsPanelSheet
import com.example.ui.shell.inferAlertEntityType
import com.example.ui.shell.resolveEntityNavigation
import com.example.ui.shell.showReplacingSnackbar
import kotlinx.coroutines.launch

/**
 * PharmacyShellV2 — Phase 1 unified adaptive shell for Pharmacy OS (Iraq Edition).
 *
 * Architectural boundaries:
 * - Organizes the app into the 4 owner-approved tracks via [AppChromeV2] and [WorkspaceRouter].
 * - Connects directly to the existing pure [com.example.simulation.engine.SimulationStore] via
 *   [PharmacySessionController] and [ActionDispatcher] without modifying engine rules.
 * - Reuses existing module screens during Phase 1 (their redesign belongs to Phases 2–3).
 * - Leaves legacy [com.example.ui.shell.WorkspaceShell] untouched for safe rollback.
 */
@Composable
fun PharmacyShellV2(
    appContainer: AppContainer,
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier,
    motionPreference: MotionPreference = MotionPreference.AUTO,
    onSelectMotionPreference: (MotionPreference) -> Unit = {},
    onSwitchToLegacyShell: (() -> Unit)? = null,
    onSwitchSystem: (() -> Unit)? = null
) {
    val store = appContainer.pharmacyStore
    val controller = remember(store) { PharmacySessionController(store) }
    val dispatcher = remember(store) { ActionDispatcher(store) }

    val simState by controller.state.collectAsStateWithLifecycle()
    val shellUiState = remember(simState) { controller.buildShellUiState(simState) }

    var savedDestKey by rememberSaveable { mutableStateOf(PharmacyDestination.DASHBOARD.key) }
    var savedBackStack by rememberSaveable { mutableStateOf(listOf<String>()) }
    var savedReqSeq by rememberSaveable { mutableStateOf(0L) }
    var savedPendingReq by rememberSaveable(stateSaver = WorkspaceNavRequestSaver) {
        mutableStateOf(null)
    }

    val router = remember {
        WorkspaceRouter(
            initialDestination = PharmacyDestination.fromKey(savedDestKey),
            initialBackStack = savedBackStack,
            initialRequestSeq = savedReqSeq,
            initialPendingRequest = savedPendingReq
        )
    }

    LaunchedEffect(router.currentDestination, router.backStack, router.requestSeq, router.pendingNavRequest) {
        savedDestKey = router.currentDestination.key
        savedBackStack = router.backStack
        savedReqSeq = router.requestSeq
        savedPendingReq = router.pendingNavRequest
    }

    var invoiceCustomerRefs by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }
    var sidebarExpanded by rememberSaveable { mutableStateOf(true) }
    var showSearchSheet by rememberSaveable { mutableStateOf(false) }
    var showAlertsSheet by rememberSaveable { mutableStateOf(false) }
    var showSessionSheet by rememberSaveable { mutableStateOf(false) }
    var showControlSheet by rememberSaveable { mutableStateOf(false) }
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }

    val saveableStateHolder = rememberSaveableStateHolder()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(controller) {
        controller.events.collect { event ->
            if (ActionDispatcher.shouldShowEventBanner(event.actionName)) {
                showReplacingSnackbar(snackbarHostState, event.summaryAr)
            }
        }
    }

    val closeDrawerIfOpen: () -> Unit = {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }
    }

    val goToDestination: (PharmacyDestination) -> Unit = { dest ->
        router.navigateTo(dest)
        closeDrawerIfOpen()
    }

    val goToModule: (WorkspaceModule) -> Unit = { module ->
        router.navigateToModule(module)
        closeDrawerIfOpen()
    }

    val openEntityTarget: (WorkspaceModule, String?, WorkspaceEntityType?, Boolean) -> Unit =
        { target, entityId, entityType, isAlert ->
            val currentModule = router.currentDestination.module
            when (val resolution = resolveEntityNavigation(simState, currentModule, target, entityId, entityType, isAlert)) {
                is EntityNavigationResolution.OpenEntity -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    router.navigateWithEntity(
                        target = PharmacyDestination.fromModule(resolution.target),
                        entityId = resolution.entityId,
                        entityType = resolution.entityType,
                        source = router.currentDestination
                    )
                }
                is EntityNavigationResolution.OpenModuleWithMessage -> {
                    scope.launch { showReplacingSnackbar(snackbarHostState, resolution.messageAr) }
                    router.navigateToModule(resolution.target)
                }
                is EntityNavigationResolution.OpenModuleOnly -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    router.navigateToModule(resolution.target)
                }
            }
            closeDrawerIfOpen()
        }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerState.isOpen && router.canNavigateBack) {
        router.navigateBack()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("workspace_shell_root")
    ) {
        val isCompact = maxWidth < 600.dp
        val isMedium = maxWidth >= 600.dp && maxWidth < 840.dp
        val isExpanded = maxWidth >= 840.dp

        val mainContent: @Composable (Modifier) -> Unit = { paneMod ->
            Column(
                modifier = paneMod
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .testTag("pharmacy_shell_v2_content")
            ) {
                TrackDestinationStrip(
                    track = router.currentTrack,
                    currentDestination = router.currentDestination,
                    badgeCountFor = shellUiState::badgeCountFor,
                    onSelectDestination = goToDestination
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AnimatedContent(
                        targetState = router.currentDestination,
                        transitionSpec = {
                            fadeIn(tween(PharmaMotion.STANDARD_MS)) togetherWith
                                fadeOut(tween(PharmaMotion.FAST_MS))
                        },
                        label = "shell_v2_destination_transition"
                    ) { dest ->
                        saveableStateHolder.SaveableStateProvider(key = "v2_${dest.key}") {
                            val activeRequest = router.activeRequestFor(dest)
                            when (dest) {
                                PharmacyDestination.DASHBOARD -> ExecutiveDashboardV2(
                                    state = simState,
                                    onOpenModule = goToModule,
                                    onReviewAlert = { dispatcher.reviewAlert(it) },
                                    onOpenAlertTarget = { target, refId ->
                                        openEntityTarget(target, refId, inferAlertEntityType(refId), true)
                                    }
                                )
                                PharmacyDestination.OPERATIONS_CENTER -> Column(modifier = Modifier.fillMaxSize()) {
                                    ShellV2OperationsBanner(
                                        shellUiState = shellUiState,
                                        onOpenInventory = { goToDestination(PharmacyDestination.INVENTORY) },
                                        onOpenPurchasing = { goToDestination(PharmacyDestination.PURCHASING) },
                                        onOpenPrescriptions = { goToDestination(PharmacyDestination.PRESCRIPTIONS) }
                                    )
                                    DigitalOfficeWorkspaceScreen(
                                        state = simState,
                                        onDispatch = dispatcher::dispatch,
                                        onOpenModule = goToModule,
                                        navRequest = activeRequest,
                                        onConsumeNavRequest = router::consumeNavRequest,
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
                                        onReturnToModule = router::returnToSource,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                PharmacyDestination.AUDIT_LOG -> ShellV2AuditDestination(state = simState)
                                PharmacyDestination.POS -> PosWorkspaceScreen(
                                    state = simState,
                                    onDispatch = dispatcher::dispatch,
                                    invoiceCustomerRefs = invoiceCustomerRefs,
                                    onAssignInvoiceCustomer = { invId, name ->
                                        invoiceCustomerRefs = invoiceCustomerRefs + (invId to name)
                                    },
                                    navRequest = activeRequest,
                                    onConsumeNavRequest = router::consumeNavRequest,
                                    onOpenMedicine = { medId ->
                                        router.navigateWithEntity(PharmacyDestination.MEDICINES, medId, WorkspaceEntityType.MEDICINE)
                                    },
                                    onOpenInventoryForMedicine = { medId ->
                                        router.navigateWithEntity(PharmacyDestination.INVENTORY, medId, WorkspaceEntityType.MEDICINE)
                                    },
                                    onOpenInventoryBatch = { batchId ->
                                        router.navigateWithEntity(PharmacyDestination.INVENTORY, batchId, WorkspaceEntityType.BATCH)
                                    },
                                    onOpenPrescriptions = { goToDestination(PharmacyDestination.PRESCRIPTIONS) },
                                    onOpenShifts = { goToDestination(PharmacyDestination.STAFF_SHIFTS) },
                                    onReturnToModule = router::returnToSource
                                )
                                PharmacyDestination.MEDICINES -> MedicinesWorkspaceScreen(
                                    state = simState,
                                    onDispatch = dispatcher::dispatch,
                                    onOpenInventory = { goToDestination(PharmacyDestination.INVENTORY) },
                                    onQuickAddToPos = { medId ->
                                        when (val res = dispatcher.quickAddToCart(medId)) {
                                            is SimActionResult.Accepted -> goToDestination(PharmacyDestination.POS)
                                            is SimActionResult.Rejected -> scope.launch {
                                                showReplacingSnackbar(snackbarHostState, res.reasonAr)
                                            }
                                        }
                                    },
                                    navRequest = activeRequest,
                                    onConsumeNavRequest = router::consumeNavRequest,
                                    onOpenInventoryForMedicine = { medId ->
                                        router.navigateWithEntity(PharmacyDestination.INVENTORY, medId, WorkspaceEntityType.MEDICINE)
                                    },
                                    onOpenPosForMedicine = { medId ->
                                        router.navigateWithEntity(PharmacyDestination.POS, medId, WorkspaceEntityType.MEDICINE)
                                    },
                                    onReturnToModule = router::returnToSource
                                )
                                PharmacyDestination.PRESCRIPTIONS -> PrescriptionsWorkspaceScreen(
                                    state = simState,
                                    onDispatch = dispatcher::dispatch,
                                    onOpenPosWithCart = {
                                        router.navigateWithOrigin(PharmacyDestination.POS, PharmacyDestination.PRESCRIPTIONS, "SELL")
                                    },
                                    navRequest = activeRequest,
                                    onConsumeNavRequest = router::consumeNavRequest,
                                    onReturnToModule = router::returnToSource
                                )
                                PharmacyDestination.INVENTORY -> InventoryWorkspaceScreen(
                                    state = simState,
                                    onDispatch = dispatcher::dispatch,
                                    navRequest = activeRequest,
                                    onConsumeNavRequest = router::consumeNavRequest,
                                    onOpenMedicine = { medId ->
                                        router.navigateWithEntity(PharmacyDestination.MEDICINES, medId, WorkspaceEntityType.MEDICINE)
                                    },
                                    onOpenPosForMedicine = { medId ->
                                        router.navigateWithEntity(PharmacyDestination.POS, medId, WorkspaceEntityType.MEDICINE)
                                    },
                                    onReturnToModule = router::returnToSource
                                )
                                PharmacyDestination.PURCHASING -> PurchasingWorkspaceScreen(
                                    state = simState,
                                    onDispatch = dispatcher::dispatch,
                                    onOpenInventory = { goToDestination(PharmacyDestination.INVENTORY) },
                                    navRequest = activeRequest,
                                    onConsumeNavRequest = router::consumeNavRequest,
                                    onOpenInventoryBatch = { batchId ->
                                        router.navigateWithEntity(PharmacyDestination.INVENTORY, batchId, WorkspaceEntityType.BATCH)
                                    },
                                    onReturnToModule = router::returnToSource
                                )
                                PharmacyDestination.FINANCE -> FinanceWorkspaceScreen(
                                    state = simState,
                                    onDispatch = dispatcher::dispatch,
                                    navRequest = activeRequest,
                                    onConsumeNavRequest = router::consumeNavRequest,
                                    onReturnToModule = router::returnToSource
                                )
                                PharmacyDestination.ANALYTICS -> AnalyticsWorkspaceScreen(
                                    state = simState,
                                    onOpenModule = goToModule
                                )
                                PharmacyDestination.STAFF_SHIFTS -> StaffShiftsWorkspaceScreen(
                                    state = simState,
                                    onDispatch = dispatcher::dispatch,
                                    navRequest = activeRequest,
                                    onConsumeNavRequest = router::consumeNavRequest,
                                    onReturnToModule = router::returnToSource
                                )
                                PharmacyDestination.IDENTITY_ACCESS -> ShellV2IdentityDestination(
                                    shellUiState = shellUiState,
                                    onOpenSessionSwitcher = { showSessionSheet = true },
                                    onRequestResetDemo = { showResetConfirm = true }
                                )
                            }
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
                    UnifiedStatusBarV2(
                        currentDestination = router.currentDestination,
                        shellUiState = shellUiState,
                        isCompact = isCompact,
                        isExpanded = isExpanded,
                        onLeadingAction = {
                            if (isExpanded) {
                                sidebarExpanded = !sidebarExpanded
                            } else {
                                scope.launch { drawerState.open() }
                            }
                        },
                        onOpenSearch = { showSearchSheet = true },
                        onOpenAlerts = { showAlertsSheet = true },
                        onOpenShifts = { goToDestination(PharmacyDestination.STAFF_SHIFTS) },
                        onOpenSessionSwitcher = { showSessionSheet = true },
                        onOpenEnvironmentControls = { showControlSheet = true }
                    )
                },
                bottomBar = {
                    if (isCompact) {
                        CompactTrackBottomBar(
                            currentTrack = router.currentTrack,
                            badgeCountFor = shellUiState::badgeCountFor,
                            onSelectTrack = { track ->
                                router.navigateToTrack(track)
                                closeDrawerIfOpen()
                            },
                            onOpenAllDestinations = { scope.launch { drawerState.open() } }
                        )
                    }
                },
                modifier = Modifier.testTag("pharmacy_shell_v2_root")
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isExpanded) {
                        ExpandedTrackSidebar(
                            currentDestination = router.currentDestination,
                            expanded = sidebarExpanded,
                            shellUiState = shellUiState,
                            badgeCountFor = shellUiState::badgeCountFor,
                            onSelectDestination = goToDestination,
                            onOpenSessionSwitcher = { showSessionSheet = true },
                            onSwitchSystem = onSwitchSystem
                        )
                        VerticalDivider(color = PharmaTheme.extendedColors.divider)
                    } else if (isMedium) {
                        MediumTrackRail(
                            currentTrack = router.currentTrack,
                            badgeCountFor = shellUiState::badgeCountFor,
                            onSelectTrack = { track ->
                                router.navigateToTrack(track)
                                closeDrawerIfOpen()
                            },
                            onOpenAllDestinations = { scope.launch { drawerState.open() } }
                        )
                        VerticalDivider(color = PharmaTheme.extendedColors.divider)
                    }
                    mainContent(Modifier.weight(1f))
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
                            .width(296.dp)
                            .testTag("v2_navigation_drawer")
                    ) {
                        TrackDrawerContent(
                            currentDestination = router.currentDestination,
                            shellUiState = shellUiState,
                            badgeCountFor = shellUiState::badgeCountFor,
                            onSelectDestination = goToDestination,
                            onOpenSessionSwitcher = {
                                closeDrawerIfOpen()
                                showSessionSheet = true
                            },
                            onSwitchSystem = onSwitchSystem?.let { switchFn ->
                                {
                                    closeDrawerIfOpen()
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
                goToModule(target)
                showSearchSheet = false
            },
            onSelectResult = { target, entityId, entityType ->
                showSearchSheet = false
                openEntityTarget(target, entityId, entityType, false)
            },
            onDismiss = { showSearchSheet = false }
        )
    }

    if (showAlertsSheet) {
        NotificationsPanelSheet(
            alerts = shellUiState.alerts,
            onReviewAlert = { dispatcher.reviewAlert(it) },
            onOpenModule = { target ->
                snackbarHostState.currentSnackbarData?.dismiss()
                goToModule(target)
                showAlertsSheet = false
            },
            onOpenAlertTarget = { target, refId ->
                showAlertsSheet = false
                openEntityTarget(target, refId, inferAlertEntityType(refId), true)
            },
            onDismiss = { showAlertsSheet = false }
        )
    }

    if (showSessionSheet) {
        DemoSessionSheet(
            state = simState,
            onDismiss = { showSessionSheet = false },
            onConfirmSwitch = { staffId, demoPin ->
                dispatcher.switchDemoUser(staffId, demoPin)
            }
        )
    }

    if (showControlSheet) {
        ShellV2ControlSheet(
            themePreference = themePreference,
            onSelectTheme = onSelectTheme,
            motionPreference = motionPreference,
            onSelectMotionPreference = onSelectMotionPreference,
            shellUiState = shellUiState,
            onOpenSessionSwitcher = { showSessionSheet = true },
            onRequestResetDemo = { showResetConfirm = true },
            onSwitchToLegacyShell = onSwitchToLegacyShell,
            onSwitchSystem = onSwitchSystem,
            onDismiss = { showControlSheet = false }
        )
    }

    if (showResetConfirm) {
        ConfirmationDialog(
            title = "إعادة ضبط بيانات العرض؟",
            message = "ستُعاد جميع العمليات والأرصدة والورديات داخل الذاكرة إلى الحالة الابتدائية.",
            confirmLabel = "إعادة الضبط",
            dismissLabel = "إلغاء",
            isDestructive = true,
            onConfirm = {
                showResetConfirm = false
                invoiceCustomerRefs = emptyMap()
                dispatcher.resetDemo()
                router.navigateTo(PharmacyDestination.DASHBOARD)
            },
            onDismiss = { showResetConfirm = false }
        )
    }
}

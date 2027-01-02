package com.example.ui.shellv2.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.model.SimulationState
import com.example.ui.navigation.WorkspaceModule

/**
 * Brand-new Executive Dashboard for Pharmacy OS (Iraq Edition) inside [com.example.ui.shellv2.PharmacyShellV2].
 *
 * Visual & structural redesign principles:
 * - Zero redundant nested headers or duplicated sub-tab strips (lives cleanly under UnifiedStatusBarV2).
 * - Asymmetric deep-emerald Command Hero combining greeting, pharmacy identity, live sales,
 *   expected shift cashbox, and smooth Bezier sparkline.
 * - Adaptive Bento layout on Tablet/Desktop (>= 840dp) vs focused triage stream on Phone (< 600dp).
 * - Explicit separation between supplier CASH payments and non-cash RETURN CREDITS.
 * - Honest in-memory Offline-First environment status.
 */
@Composable
fun ExecutiveDashboardV2(
    state: SimulationState,
    onOpenModule: (WorkspaceModule) -> Unit,
    onReviewAlert: (String) -> Unit,
    onOpenAlertTarget: (WorkspaceModule, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = remember(state) { ExecutiveDashboardSnapshotBuilder.build(state) }
    val extended = PharmaTheme.extendedColors
    val spacing = PharmaTheme.spacing

    var previewInvoiceId by rememberSaveable { mutableStateOf<String?>(null) }
    val previewInvoice = remember(state.invoices, previewInvoiceId) {
        previewInvoiceId?.let { id -> state.invoices.firstOrNull { it.id == id } }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp
        val isMedium = maxWidth >= 600.dp && maxWidth < 840.dp
        val horizontalPadding = if (isExpanded) spacing.lg else spacing.md
        val sectionGap = if (isExpanded) 16.dp else 12.dp

        // Calm atmospheric emerald glow wash behind top command zone
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(extended.ambientGlow, Color.Transparent)
                    )
                )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = spacing.maxWorkspaceWidth)
                .align(Alignment.TopCenter)
                .testTag("workspace_dashboard"),
            contentPadding = PaddingValues(
                horizontal = horizontalPadding,
                vertical = if (isExpanded) 16.dp else 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(sectionGap)
        ) {
            // 1. Signature Executive Hero Command Canvas
            item(key = "exec_hero") {
                ExecutiveHeroCommandCanvas(
                    snapshot = snapshot,
                    onOpenPos = { onOpenModule(WorkspaceModule.POS) },
                    onOpenShifts = { onOpenModule(WorkspaceModule.STAFF_SHIFTS) }
                )
            }

            // 2. Smart Operational Action Dock
            item(key = "exec_action_dock") {
                ExecutiveSmartActionDock(
                    snapshot = snapshot,
                    onOpenModule = onOpenModule
                )
            }

            // 3. Attention Center & Inventory Risk Radar (Bento Pair on Medium/Expanded)
            item(key = "exec_ops_bento") {
                if (isExpanded || isMedium) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(sectionGap),
                        verticalAlignment = Alignment.Top
                    ) {
                        ExecutiveAttentionCenterCard(
                            snapshot = snapshot,
                            onReviewAlert = onReviewAlert,
                            onOpenAlertTarget = onOpenAlertTarget,
                            onOpenPrescriptions = { onOpenModule(WorkspaceModule.PRESCRIPTIONS) },
                            onOpenPurchasing = { onOpenModule(WorkspaceModule.PURCHASING) },
                            modifier = Modifier.weight(if (isExpanded) 0.56f else 0.52f)
                        )
                        ExecutiveInventoryRadarCard(
                            snapshot = snapshot,
                            onOpenInventory = { onOpenModule(WorkspaceModule.INVENTORY) },
                            modifier = Modifier.weight(if (isExpanded) 0.44f else 0.48f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(sectionGap)) {
                        ExecutiveAttentionCenterCard(
                            snapshot = snapshot,
                            onReviewAlert = onReviewAlert,
                            onOpenAlertTarget = onOpenAlertTarget,
                            onOpenPrescriptions = { onOpenModule(WorkspaceModule.PRESCRIPTIONS) },
                            onOpenPurchasing = { onOpenModule(WorkspaceModule.PURCHASING) }
                        )
                        ExecutiveInventoryRadarCard(
                            snapshot = snapshot,
                            onOpenInventory = { onOpenModule(WorkspaceModule.INVENTORY) }
                        )
                    }
                }
            }

            // 4. Financial Command Deck (Sales Trend + Cash Collection | Supplier Obligations Cash vs Credits)
            item(key = "exec_finance_bento") {
                if (isExpanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(sectionGap),
                        verticalAlignment = Alignment.Top
                    ) {
                        ExecutiveSalesAndCollectionCard(
                            snapshot = snapshot,
                            onOpenAnalytics = { onOpenModule(WorkspaceModule.ANALYTICS) },
                            onOpenFinance = { onOpenModule(WorkspaceModule.FINANCE) },
                            modifier = Modifier.weight(0.58f)
                        )
                        ExecutiveSupplierObligationsCard(
                            snapshot = snapshot,
                            onOpenPurchasing = { onOpenModule(WorkspaceModule.PURCHASING) },
                            onOpenFinance = { onOpenModule(WorkspaceModule.FINANCE) },
                            modifier = Modifier.weight(0.42f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(sectionGap)) {
                        ExecutiveSalesAndCollectionCard(
                            snapshot = snapshot,
                            onOpenAnalytics = { onOpenModule(WorkspaceModule.ANALYTICS) },
                            onOpenFinance = { onOpenModule(WorkspaceModule.FINANCE) }
                        )
                        ExecutiveSupplierObligationsCard(
                            snapshot = snapshot,
                            onOpenPurchasing = { onOpenModule(WorkspaceModule.PURCHASING) },
                            onOpenFinance = { onOpenModule(WorkspaceModule.FINANCE) }
                        )
                    }
                }
            }

            // 5. Activity Deck (Open Internal POs | Recent Invoices)
            item(key = "exec_activity_deck") {
                if (isExpanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(sectionGap),
                        verticalAlignment = Alignment.Top
                    ) {
                        ExecutiveOpenInternalPosCard(
                            openPos = snapshot.openPurchaseOrders,
                            supplierNameById = snapshot.supplierNameById,
                            onOpenPurchasing = { onOpenModule(WorkspaceModule.PURCHASING) },
                            modifier = Modifier.weight(0.5f)
                        )
                        ExecutiveRecentInvoicesCard(
                            invoices = snapshot.recentInvoices,
                            onSelectInvoice = { previewInvoiceId = it },
                            onOpenPos = { onOpenModule(WorkspaceModule.POS) },
                            modifier = Modifier.weight(0.5f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(sectionGap)) {
                        ExecutiveOpenInternalPosCard(
                            openPos = snapshot.openPurchaseOrders,
                            supplierNameById = snapshot.supplierNameById,
                            onOpenPurchasing = { onOpenModule(WorkspaceModule.PURCHASING) }
                        )
                        ExecutiveRecentInvoicesCard(
                            invoices = snapshot.recentInvoices,
                            onSelectInvoice = { previewInvoiceId = it },
                            onOpenPos = { onOpenModule(WorkspaceModule.POS) }
                        )
                    }
                }
            }

            // 6. Honest Environment Footer
            item(key = "exec_footer") {
                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = extended.subtleSurface.copy(alpha = 0.65f),
                    border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exec_dash_footer")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "بيانات محاكاة محلية داخل الذاكرة (Offline-First) • لا توجد مصادقة حقيقية أو مزامنة سحابية • ${snapshot.medicineCount} صنف دوائي و${snapshot.supplierCount} موردين مسجلين.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (previewInvoice != null) {
        ExecutiveInvoicePreviewSheet(
            invoice = previewInvoice,
            onOpenPos = { onOpenModule(WorkspaceModule.POS) },
            onDismiss = { previewInvoiceId = null }
        )
    }
}

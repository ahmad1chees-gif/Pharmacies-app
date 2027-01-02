package com.example.ui.shellv2.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.model.SimAlert
import com.example.simulation.model.SimAlertSeverity
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.PharmaBarSegment
import com.example.ui.components.PharmaStackedSegmentBar
import com.example.ui.navigation.WorkspaceModule

/**
 * Prioritized Pharmacist Attention Center.
 * Surfaces critical/warning/info operational actions with one-tap target routing
 * and instant review dismissal, plus live pending Rx / PO triage pills.
 */
@Composable
fun ExecutiveAttentionCenterCard(
    snapshot: ExecutiveDashboardSnapshot,
    onReviewAlert: (String) -> Unit,
    onOpenAlertTarget: (WorkspaceModule, String?) -> Unit,
    onOpenPrescriptions: () -> Unit,
    onOpenPurchasing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    var showAll by rememberSaveable { mutableStateOf(false) }
    val visibleAlerts = if (showAll) snapshot.alerts else snapshot.alerts.take(3)

    Surface(
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(
            width = PharmaTheme.elevation.hairlineWidth,
            color = if (snapshot.criticalAlertsCount > 0) scheme.error.copy(alpha = 0.35f) else extended.divider
        ),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("dash_alerts")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(PharmaTheme.shapes.small)
                            .background(
                                if (snapshot.alerts.isEmpty()) extended.successContainer
                                else if (snapshot.criticalAlertsCount > 0) extended.criticalContainer
                                else extended.warningContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (snapshot.alerts.isEmpty()) Icons.Outlined.CheckCircle else Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = if (snapshot.alerts.isEmpty()) scheme.primary
                            else if (snapshot.criticalAlertsCount > 0) scheme.error
                            else extended.warning,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "مركز الانتباه والإجراءات",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (snapshot.alerts.isEmpty()) "كل الإجراءات العاجلة مكتملة" else "مرتّبة حسب الأولوية التشغيلية",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                BusinessStatusChip(
                    label = if (snapshot.alerts.isEmpty()) "مستقر" else "${snapshot.alerts.size} تنبيه",
                    tone = when {
                        snapshot.criticalAlertsCount > 0 -> BusinessStatusTone.CRITICAL
                        snapshot.alerts.isNotEmpty() -> BusinessStatusTone.WARNING
                        else -> BusinessStatusTone.SUCCESS
                    }
                )
            }

            // Live triage queue strip (Pending Rx & Open Internal POs)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TriageQueuePill(
                    label = "وصفات بانتظار الصرف",
                    count = snapshot.rxStats.pendingActionCount,
                    tone = if (snapshot.rxStats.pendingActionCount > 0) BusinessStatusTone.WARNING else BusinessStatusTone.SUCCESS,
                    onClick = onOpenPrescriptions,
                    modifier = Modifier.weight(1f)
                )
                TriageQueuePill(
                    label = "طلبات داخلية GRN",
                    count = snapshot.openPurchaseOrders.size,
                    tone = if (snapshot.openPurchaseOrders.isNotEmpty()) BusinessStatusTone.INFO else BusinessStatusTone.SUCCESS,
                    onClick = onOpenPurchasing,
                    modifier = Modifier.weight(1f)
                )
            }

            if (snapshot.alerts.isEmpty()) {
                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = extended.successContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "لا توجد تنبيهات غير مراجَعة حالياً. استمر في متابعة المبيعات والوردية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.onSuccessContainer
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visibleAlerts.forEach { alert ->
                        AttentionAlertRow(
                            alert = alert,
                            onReview = { onReviewAlert(alert.id) },
                            onOpen = {
                                onOpenAlertTarget(WorkspaceModule.fromId(alert.relatedSectionId), alert.referenceId)
                            }
                        )
                    }
                }
                AnimatedVisibility(visible = snapshot.alerts.size > 3) {
                    TextButton(
                        onClick = { showAll = !showAll },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(if (showAll) "عرض أهم 3 تنبيهات" else "عرض جميع التنبيهات (${snapshot.alerts.size})")
                    }
                }
            }
        }
    }
}

@Composable
private fun TriageQueuePill(
    label: String,
    count: Int,
    tone: BusinessStatusTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val bg = when (tone) {
        BusinessStatusTone.WARNING -> extended.warningContainer.copy(alpha = 0.55f)
        BusinessStatusTone.INFO -> extended.infoContainer.copy(alpha = 0.55f)
        BusinessStatusTone.CRITICAL -> extended.criticalContainer.copy(alpha = 0.55f)
        BusinessStatusTone.SUCCESS -> extended.successContainer.copy(alpha = 0.5f)
        BusinessStatusTone.NEUTRAL -> extended.subtleSurface
    }
    val fg = when (tone) {
        BusinessStatusTone.WARNING -> extended.warning
        BusinessStatusTone.INFO -> extended.info
        BusinessStatusTone.CRITICAL -> scheme.error
        BusinessStatusTone.SUCCESS -> scheme.primary
        BusinessStatusTone.NEUTRAL -> scheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = PharmaTheme.shapes.small,
        color = bg,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, fg.copy(alpha = 0.22f)),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = count.toString(),
                style = PharmaNumericStyles.tableAmount,
                fontWeight = FontWeight.Bold,
                color = fg,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

@Composable
private fun AttentionAlertRow(
    alert: SimAlert,
    onReview: () -> Unit,
    onOpen: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val (accent: Color, bg: Color, icon: ImageVector) = when (alert.severity) {
        SimAlertSeverity.CRITICAL -> Triple(scheme.error, extended.criticalContainer.copy(alpha = 0.42f), Icons.Outlined.ErrorOutline)
        SimAlertSeverity.WARNING -> Triple(extended.warning, extended.warningContainer.copy(alpha = 0.42f), Icons.Outlined.WarningAmber)
        SimAlertSeverity.INFO -> Triple(extended.info, extended.infoContainer.copy(alpha = 0.42f), Icons.Outlined.Info)
    }

    Surface(
        shape = PharmaTheme.shapes.small,
        color = bg,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, accent.copy(alpha = 0.2f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exec_alert_row_${alert.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(64.dp)
                    .background(accent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                    Text(
                        text = alert.title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = alert.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 6.dp)
            ) {
                TextButton(
                    onClick = onOpen,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("فتح", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onReview,
                    border = BorderStroke(PharmaTheme.elevation.hairlineWidth, accent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("exec_alert_review_${alert.id}")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "تمت المراجعة", modifier = Modifier.size(15.dp), tint = accent)
                }
            }
        }
    }
}

/**
 * Inventory Health & Expiry Risk Radar card.
 * Combines live stock bucket composition, 30/60/90-day expiry risk horizons,
 * and low-stock watchlist computed against real [SimMedicine.reorderLevelPacks].
 */
@Composable
fun ExecutiveInventoryRadarCard(
    snapshot: ExecutiveDashboardSnapshot,
    onOpenInventory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val extended = PharmaTheme.extendedColors
    val buckets = snapshot.stockBuckets

    val stockSegments = remember(buckets, extended, scheme) {
        listOf(
            PharmaBarSegment(buckets.available.toLong(), scheme.primary, "متاح"),
            PharmaBarSegment(buckets.reserved.toLong(), extended.info, "محجوز"),
            PharmaBarSegment(buckets.damaged.toLong(), extended.warning, "تالف"),
            PharmaBarSegment(buckets.isolated.toLong(), scheme.error, "معزول")
        )
    }

    Surface(
        shape = PharmaTheme.shapes.medium,
        color = extended.cardSurface,
        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dash_kpi_stock")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(PharmaTheme.shapes.small)
                            .background(extended.infoContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = extended.info,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "رادار المخزون والصلاحية",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "قيمة البيع القابل للصرف: ${SimulationCalculators.formatIqd(snapshot.analytics.sellableInventoryValueIqd)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                TextButton(
                    onClick = onOpenInventory,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("المخزون")
                }
            }

            // Stock composition bar + compact legend
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PharmaStackedSegmentBar(segments = stockSegments, height = 8.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BucketDotLabel("متاح", buckets.available, scheme.primary)
                    BucketDotLabel("محجوز", buckets.reserved, extended.info)
                    BucketDotLabel("تالف", buckets.damaged, extended.warning)
                    BucketDotLabel("معزول", buckets.isolated, scheme.error)
                }
            }

            HorizontalDivider(color = extended.divider)

            // 30 / 60 / 90-day Expiry Risk Horizons
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.testTag("dash_kpi_expiry")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = if (snapshot.nearExpiryBatches.isNotEmpty()) extended.warning else scheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "أفق مخاطر انتهاء الصلاحية (FEFO)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    snapshot.analytics.expiryRiskBuckets.forEach { bucket ->
                        val accent = when {
                            bucket.batchCount == 0 -> scheme.primary
                            bucket.maxDays <= 30 -> scheme.error
                            bucket.maxDays <= 60 -> extended.warning
                            else -> extended.info
                        }
                        Surface(
                            shape = PharmaTheme.shapes.small,
                            color = extended.subtleSurface.copy(alpha = 0.72f),
                            border = BorderStroke(
                                PharmaTheme.elevation.hairlineWidth,
                                if (bucket.batchCount > 0) accent.copy(alpha = 0.25f) else extended.divider
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "≤ ${bucket.maxDays} يوم",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${bucket.batchCount} دفعة",
                                    style = PharmaNumericStyles.tableAmount,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${bucket.totalUnits} علبة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Low-stock watchlist (real reorderLevelPacks threshold)
            if (snapshot.lowStockItems.isNotEmpty()) {
                HorizontalDivider(color = extended.divider)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "أصناف وصلت حد إعادة الطلب (${snapshot.lowStockItems.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    snapshot.lowStockItems.take(3).forEach { item ->
                        val barColor = if (item.isOutOfStock) scheme.error else extended.warning
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = item.tradeName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${item.sellablePacks} / ${item.reorderLevelPacks} ${item.packUnitLabel}",
                                    style = PharmaNumericStyles.tableCell,
                                    fontWeight = FontWeight.SemiBold,
                                    color = barColor
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(extended.subtleSurface)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(item.ratio.coerceAtLeast(0.06f))
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(barColor)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BucketDotLabel(label: String, count: Int, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = "$label $count",
            style = PharmaNumericStyles.tableCell,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

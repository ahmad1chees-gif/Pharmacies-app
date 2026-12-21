package com.example.presentation.showcase.modules.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.components.BadgeTone
import com.example.core.components.InfoKeyValueRow
import com.example.core.components.MiniBarChartCard
import com.example.core.components.PharmaCard
import com.example.core.components.SectionHeader
import com.example.core.components.ShowcaseMetricTile
import com.example.core.components.StatusBadge
import com.example.data.showcase.PhaseP2DemoDataSource
import com.example.data.showcase.ShowcaseDemoDataSource
import com.example.domain.model.AdminAlertItem
import com.example.domain.model.AdminAlertSeverity
import com.example.domain.model.DemoKpiMetric
import com.example.domain.model.PermissionLevel
import com.example.domain.model.ShowcaseAccentTone
import com.example.designsystem.theme.PharmaTheme
import com.example.presentation.showcase.modules.ModuleShowcaseTopHeader
import com.example.presentation.showcase.modules.ModuleTabStrip

@Composable
fun PharmacyAdminShowcaseScreen(
    onMarkVisited: (String) -> Unit,
    onOpenRelatedSection: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) { onMarkVisited("sec_01") }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var reviewedAlertIds by rememberSaveable { mutableStateOf(listOf<String>()) }
    var selectedRoleId by rememberSaveable { mutableStateOf(PhaseP2DemoDataSource.adminRoles.first().id) }

    val alerts = PhaseP2DemoDataSource.adminAlerts
    val activeAlertCount = alerts.count { it.id !in reviewedAlertIds }
    val spacing = PharmaTheme.spacing

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = spacing.maxContentWidth)
                .testTag("admin_showcase_list"),
            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                ModuleShowcaseTopHeader(
                    sectionNumber = "01",
                    title = "إدارة الصيدلية",
                    subtitle = "لوحة تحكم تنفيذية، تنبيهات إدارية، أدوار وصلاحيات، والفروع",
                    demoBadgeText = "لوحة تصورية تفاعلية • بيانات تجريبية غير حقيقية",
                    onBack = onBack
                )
            }

            item {
                ModuleTabStrip(
                    tabs = listOf("لوحة القيادة", "الأدوار والصلاحيات", "الصيدلية والفروع"),
                    selectedIndex = selectedTab,
                    onSelectTab = { selectedTab = it },
                    tabTagPrefix = "admin_tab",
                    badgeCounts = if (activeAlertCount > 0) mapOf(0 to activeAlertCount) else emptyMap()
                )
            }

            when (selectedTab) {
                0 -> {
                    item {
                        val adminKpis = listOf(
                            DemoKpiMetric("ak_1", "فواتير اليوم (تجريبي)", "84", "متوسط 17,400 د.ع", ShowcaseAccentTone.PRIMARY),
                            DemoKpiMetric("ak_2", "النشاط الأسبوعي", "10.2M د.ع", "7 أيام توضيحية", ShowcaseAccentTone.SECONDARY),
                            DemoKpiMetric("ak_3", "أصناف المخزون", "1,420", "96 قريب الانتهاء", ShowcaseAccentTone.WARNING),
                            DemoKpiMetric("ak_4", "فريق العمل المناوب", "7 موظفين", "3 ورديات يومية", ShowcaseAccentTone.INFO)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                ShowcaseMetricTile(adminKpis[0], Modifier.weight(1f))
                                ShowcaseMetricTile(adminKpis[1], Modifier.weight(1f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                ShowcaseMetricTile(adminKpis[2], Modifier.weight(1f))
                                ShowcaseMetricTile(adminKpis[3], Modifier.weight(1f))
                            }
                        }
                    }

                    item {
                        MiniBarChartCard(
                            title = "نبض الأداء الأسبوعي (توضيحي)",
                            subtitle = "مقارنة النشاط اليومي بآلاف الدنانير العراقية",
                            bars = ShowcaseDemoDataSource.weeklySalesDemoBars,
                            demoBadgeText = "تجريبي"
                        )
                    }

                    item {
                        SectionHeader(
                            title = "التنبيهات الإدارية التجريبية",
                            subtitle = if (activeAlertCount == 0) "تمت مراجعة جميع التنبيهات" else "$activeAlertCount تنبيهات بانتظار المراجعة",
                            icon = Icons.Filled.NotificationsActive,
                            trailing = {
                                if (reviewedAlertIds.isNotEmpty()) {
                                    TextButton(
                                        onClick = { reviewedAlertIds = emptyList() },
                                        modifier = Modifier.testTag("admin_restore_alerts_button")
                                    ) {
                                        Text("إعادة العرض")
                                    }
                                }
                            }
                        )
                    }

                    items(alerts, key = { it.id }) { alert ->
                        val isReviewed = alert.id in reviewedAlertIds
                        AdminAlertCard(
                            alert = alert,
                            isReviewed = isReviewed,
                            onToggleReview = {
                                reviewedAlertIds = if (isReviewed) {
                                    reviewedAlertIds - alert.id
                                } else {
                                    reviewedAlertIds + alert.id
                                }
                            },
                            onOpenRelated = {
                                alert.relatedSectionId?.let(onOpenRelatedSection)
                            }
                        )
                    }
                }

                1 -> {
                    item {
                        PharmaCard(modifier = Modifier.fillMaxWidth()) {
                            SectionHeader(
                                title = "الأدوار والصلاحيات (عرض بصري)",
                                subtitle = "اختر دوراً لمعاينة نطاق الوصول المخطط له",
                                icon = Icons.Filled.Shield
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PhaseP2DemoDataSource.adminRoles.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { role ->
                                            val selected = role.id == selectedRoleId
                                            FilterChip(
                                                selected = selected,
                                                onClick = { selectedRoleId = role.id },
                                                label = {
                                                    Text(
                                                        text = role.title,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        maxLines = 1
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = PharmaTheme.extendedColors.successContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("admin_role_${role.id}")
                                            )
                                        }
                                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        val role = PhaseP2DemoDataSource.adminRoles.firstOrNull { it.id == selectedRoleId }
                            ?: PhaseP2DemoDataSource.adminRoles.first()
                        PharmaCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_permission_matrix")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = role.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = role.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusBadge(
                                    label = "${role.memberCount} أعضاء",
                                    tone = BadgeTone.NEUTRAL
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = PharmaTheme.extendedColors.divider)
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                PhaseP2DemoDataSource.adminPermissionDomains.forEach { (domainKey, domainLabel) ->
                                    val level = role.permissions[domainKey] ?: PermissionLevel.NONE
                                    val (badgeLabel, tone) = when (level) {
                                        PermissionLevel.FULL -> "صلاحية كاملة" to BadgeTone.SUCCESS
                                        PermissionLevel.LIMITED -> "وصول محدود" to BadgeTone.WARNING
                                        PermissionLevel.NONE -> "غير متاح" to BadgeTone.NEUTRAL
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = domainLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        StatusBadge(label = badgeLabel, tone = tone)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    items(PhaseP2DemoDataSource.pharmacyBranches, key = { it.id }) { branch ->
                        PharmaCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(PharmaTheme.extendedColors.successContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Business,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = branch.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = branch.cityArea,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                StatusBadge(
                                    label = if (branch.isMain) "الفرع الرئيسي" else "تخطيط مستقبلي",
                                    tone = if (branch.isMain) BadgeTone.SUCCESS else BadgeTone.NEUTRAL
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            InfoKeyValueRow(label = "ساعات العمل (مثال)", value = branch.workingHours, icon = Icons.Filled.Schedule)
                            Spacer(modifier = Modifier.height(8.dp))
                            InfoKeyValueRow(label = "حالة الوردية", value = branch.shiftStatus, icon = Icons.Filled.AdminPanelSettings)
                            Spacer(modifier = Modifier.height(8.dp))
                            InfoKeyValueRow(label = "الصيدلي المسؤول", value = branch.pharmacistLead, icon = Icons.Filled.LocationOn)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(spacing.xs)) }
        }
    }
}

@Composable
private fun AdminAlertCard(
    alert: AdminAlertItem,
    isReviewed: Boolean,
    onToggleReview: () -> Unit,
    onOpenRelated: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val (label, tone) = when (alert.severity) {
        AdminAlertSeverity.CRITICAL -> "حرج" to BadgeTone.CRITICAL
        AdminAlertSeverity.WARNING -> "تنبيه" to BadgeTone.WARNING
        AdminAlertSeverity.INFO -> "معلومة" to BadgeTone.NEUTRAL
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_alert_${alert.id}"),
        shape = MaterialTheme.shapes.large,
        color = if (isReviewed) extended.subtleSurface.copy(alpha = 0.6f) else extended.cardSurface,
        border = BorderStroke(1.dp, extended.divider),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(PharmaTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(
                    label = if (isReviewed) "تمت المراجعة" else label,
                    tone = if (isReviewed) BadgeTone.SUCCESS else tone,
                    icon = if (isReviewed) Icons.Filled.CheckCircle else null
                )
                Text(
                    text = alert.timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = alert.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = if (isReviewed) FontWeight.Normal else FontWeight.SemiBold
            )
            Text(
                text = alert.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onToggleReview,
                    modifier = Modifier.testTag("admin_alert_toggle_${alert.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DoneAll,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(if (isReviewed) "إعادة كنشط" else "تأكيد المراجعة")
                }
                if (alert.relatedSectionId != null) {
                    TextButton(onClick = onOpenRelated) {
                        Text("معاينة القسم")
                    }
                }
            }
        }
    }
}

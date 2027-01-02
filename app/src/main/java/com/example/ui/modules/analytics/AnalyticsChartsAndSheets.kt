package com.example.ui.modules.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaNumericStyles
import com.example.designsystem.theme.PharmaTheme
import com.example.simulation.calc.SimulationCalculators
import com.example.simulation.engine.SimDailySalesPoint
import com.example.simulation.engine.SimPeriodReport
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DocumentPreviewSurface
import com.example.ui.components.KpiStripCell
import com.example.ui.components.PharmaBarTrendChart
import com.example.ui.components.PharmaModalBottomSheet
import com.example.ui.components.PharmaSurfaceDefaults

data class AnalyticsMetricDetail(
    val title: String,
    val primaryValue: String,
    val formulaAr: String,
    val sourceLabelAr: String,
    val breakdown: List<Pair<String, String>>,
    val noteAr: String? = null
)

@Composable
fun AnalyticsMetricTile(
    label: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    KpiStripCell(
        label = label,
        value = value,
        supportingText = subtitle,
        accentColor = accentColor,
        showInfoHint = true,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it }
    )
}

/**
 * Delegates directly to the shared [PharmaBarTrendChart] so Dashboard and Analytics stay visually
 * consistent with accurate compact IQD labels and dynamically measured axis alignment.
 */
@Composable
fun DailySalesTrendCanvasChart(
    points: List<SimDailySalesPoint>,
    modifier: Modifier = Modifier
) {
    PharmaBarTrendChart(
        points = points,
        modifier = modifier,
        chartHeight = 160.dp,
        showBarValues = true,
        showChartSurface = true,
        baselineLegend = "أيام مرجعية سابقة (ثابتة)",
        liveLegend = "اليوم الحي (محسوب من الفواتير)"
    )
}

@Composable
fun ProportionalBarRow(
    label: String,
    valueText: String,
    ratio: Float,
    barColor: Color,
    modifier: Modifier = Modifier,
    sublabel: String? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    val clamped = ratio.coerceIn(0f, 1f)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!sublabel.isNullOrBlank()) {
                    Text(
                        text = sublabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = valueText,
                style = PharmaNumericStyles.tableAmount,
                color = scheme.onSurface,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(PharmaTheme.shapes.extraSmall)
                .background(extended.subtleSurface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (clamped > 0f) clamped.coerceAtLeast(0.03f) else 0f)
                    .height(8.dp)
                    .clip(PharmaTheme.shapes.extraSmall)
                    .background(barColor)
            )
        }
    }
}

@Composable
fun MetricDetailDialog(
    detail: AnalyticsMetricDetail,
    onDismiss: () -> Unit
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = PharmaSurfaceDefaults.dialogShape,
        containerColor = PharmaSurfaceDefaults.dialogContainerColor,
        tonalElevation = PharmaSurfaceDefaults.dialogTonalElevation,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    detail.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                BusinessStatusChip(label = detail.sourceLabelAr, tone = BusinessStatusTone.INFO)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = PharmaTheme.shapes.small,
                    color = extended.subtleSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("القيمة الحالية المحسوبة", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        Text(detail.primaryValue, style = PharmaNumericStyles.kpiValue, color = scheme.primary)
                    }
                }
                Text("طريقة الاحتساب:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(detail.formulaAr, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                if (detail.breakdown.isNotEmpty()) {
                    HorizontalDivider(color = extended.divider)
                    detail.breakdown.forEach { (k, v) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(k, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Text(v, style = PharmaNumericStyles.tableAmount, color = scheme.onSurface)
                        }
                    }
                }
                if (!detail.noteAr.isNullOrBlank()) {
                    Surface(
                        shape = PharmaTheme.shapes.small,
                        color = extended.warningContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = detail.noteAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.onWarningContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ana_metric_detail_close")
            ) {
                Text("إغلاق")
            }
        }
    )
}

@Composable
fun PeriodReportPreviewDialog(
    report: SimPeriodReport,
    dateLabel: String,
    docCode: String,
    onDismiss: () -> Unit,
    isDailySelected: Boolean = true,
    onSelectPeriod: ((Boolean) -> Unit)? = null
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    PharmaModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp)
                    .testTag("ana_report_preview_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "معاينة التقرير التوضيحي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("ana_report_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق المعاينة")
                    }
                }

                if (onSelectPeriod != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ana_report_period_toggle"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = isDailySelected,
                            onClick = { onSelectPeriod(true) },
                            label = {
                                Text(
                                    "التقرير اليومي",
                                    fontWeight = if (isDailySelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            shape = PharmaTheme.shapes.small,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scheme.primaryContainer,
                                selectedLabelColor = scheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ana_report_toggle_daily")
                        )
                        FilterChip(
                            selected = !isDailySelected,
                            onClick = { onSelectPeriod(false) },
                            label = {
                                Text(
                                    "التقرير التراكمي",
                                    fontWeight = if (!isDailySelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            shape = PharmaTheme.shapes.small,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = scheme.primaryContainer,
                                selectedLabelColor = scheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ana_report_toggle_cumulative")
                        )
                    }
                }

                DocumentPreviewSurface(
                    documentType = report.periodLabelAr,
                    documentNumber = docCode,
                    dateLabel = dateLabel,
                    headerSubtitle = "بيانات حية من بيئة المحاكاة المحلية (غير قانوني)",
                    stampText = "محاكاة توضيحية"
                ) {
                    ReportLine("عدد الفواتير", "${report.invoiceCount} فاتورة")
                    ReportLine("عدد المرتجعات", "${report.returnCount} مرتجع")
                    ReportLine("صافي المبيعات", SimulationCalculators.formatIqd(report.netSalesIqd), bold = true)
                    ReportLine("التكلفة التقديرية للبضاعة (COGS)", SimulationCalculators.formatIqd(report.estimatedCogsIqd))
                    ReportLine("مجمل الربح التقديري", SimulationCalculators.formatIqd(report.estimatedGrossProfitIqd), bold = true)
                    HorizontalDivider(color = extended.divider)
                    ReportLine("التحصيلات النقدية من العملاء", SimulationCalculators.formatIqd(report.cashCollectedIqd))
                    ReportLine("المدفوعات النقدية للموردين", SimulationCalculators.formatIqd(report.supplierPaidIqd))
                    HorizontalDivider(color = extended.divider)
                    Surface(
                        shape = PharmaTheme.shapes.small,
                        color = extended.warningContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "بند تجريبي معزول عن المبيعات وصندوق البيع",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = extended.onWarningContainer
                            )
                            ReportLine(
                                "المصروفات التشغيلية التجريبية",
                                SimulationCalculators.formatIqd(report.demoExpensesTotalIqd)
                            )
                            ReportLine(
                                "النتيجة التشغيلية التوضيحية",
                                SimulationCalculators.formatIqd(report.illustrativeOperatingResultIqd),
                                bold = true
                            )
                        }
                    }
                    Text(
                        text = "تنويه: هذا التقرير للاستعراض التصوري داخل بيئة المحاكاة فقط ولا يُعد تقريراً ضريبياً أو قيداً محاسبياً قانونياً.",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 48.dp)
                ) {
                    Text("إغلاق المعاينة")
                }
            }
        }
    }
}

@Composable
private fun ReportLine(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = PharmaNumericStyles.tableAmount,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

package com.example.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Warehouse
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.MotionPreference
import com.example.domain.model.ThemePreference
import com.example.ui.components.BusinessStatusChip
import com.example.ui.components.BusinessStatusTone
import com.example.ui.components.DemoDataIndicator
import com.example.ui.components.PharmaEmoji
import com.example.ui.components.PharmaEmojiGlyph
import com.example.ui.components.PharmaInlineBanner

/**
 * Arabic RTL entry portal for the Dual-System Pharmaceutical Ecosystem (Phase 1).
 *
 * Presents:
 * 1. Pharmacy Management System (fully active — wraps existing 10-module workspace untouched).
 * 2. Pharmaceutical Wholesaler Management System (honest coming-soon planning preview).
 *
 * Preserves theme & motion preferences right from the gate while staying calm and uncluttered
 * across Compact, Medium, and Expanded viewports in both light and dark modes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemSelectorScreen(
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    motionPreference: MotionPreference,
    onSelectMotionPreference: (MotionPreference) -> Unit,
    onEnterPharmacy: () -> Unit,
    onEnterWholesalerPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme
    var showPreferencesSheet by rememberSaveable { mutableStateOf(false) }

    val ambientWash = remember(extended) {
        Brush.verticalGradient(colors = listOf(extended.ambientGlow, Color.Transparent))
    }

    Scaffold(
        containerColor = scheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        modifier = modifier
            .fillMaxSize()
            .testTag("eco_system_selector_screen")
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(ambientWash)
            )

            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                val isWide = maxWidth >= 720.dp
                val horizontalPadding = if (isWide) 28.dp else 16.dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 960.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = horizontalPadding, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Top brand & preferences bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(PharmaTheme.shapes.small)
                                .background(scheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalPharmacy,
                                contentDescription = "شعار المنظومة الصيدلانية",
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "المنظومة الصيدلانية",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "بوابة اختيار نظام التشغيل",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { showPreferencesSheet = true },
                            modifier = Modifier.testTag("eco_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "إعدادات المظهر والحركة",
                                tint = scheme.onSurfaceVariant
                            )
                        }
                    }

                    // Calm hero heading
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DemoDataIndicator(label = "نموذج ترويجي • محلي بدون إنترنت")
                            BusinessStatusChip(
                                label = "معمارية ثنائية الأنظمة",
                                tone = BusinessStatusTone.INFO
                            )
                        }
                        Text(
                            text = "اختر مساحة العمل المناسبة",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "نظامان مستقلان ضمن هوية بصرية موحدة، مع فصل كامل للبيانات والحسابات والمخزونات بين الصيدلية والمذخر.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }

                    // Dual System Cards
                    if (isWide) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            SystemPortalCard(
                                emoji = PharmaEmoji.MODULE_ADMIN,
                                icon = Icons.Outlined.LocalPharmacy,
                                title = "نظام إدارة الصيدليات",
                                subtitle = "تجزئة وصرف مباشر للمرضى",
                                statusLabel = "متاح الآن • 10 وحدات",
                                statusTone = BusinessStatusTone.SUCCESS,
                                description = "بيئة تشغيلية تفاعلية كاملة تغطي نقطة البيع، الوصفات، الأدوية، المخزون والدفعات، المشتريات، المالية، الورديات، المكتب الرقمي، والتحليلات.",
                                highlights = listOf("نقطة البيع POS", "المخزون وFEFO", "الوصفات", "المالية والورديات"),
                                ctaLabel = "الدخول إلى نظام الصيدلية",
                                isPrimary = true,
                                ctaTestTag = "eco_enter_pharmacy_button",
                                onClick = onEnterPharmacy,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("eco_card_pharmacy")
                            )
                            SystemPortalCard(
                                emoji = "🏭",
                                icon = Icons.Outlined.Warehouse,
                                title = "نظام إدارة المذاخر",
                                subtitle = "توزيع دوائي B2B للصيدليات",
                                statusLabel = "متاح الآن • 5 وحدات أساسية",
                                statusTone = BusinessStatusTone.INFO,
                                description = "نواة مستقلة تضم لوحة التحكم، المنتجات والمخزون المستودعي، طلبات الصيدليات وحجز FEFO، العملاء وسقوف الائتمان، وفواتير الجملة والذمم.",
                                highlights = listOf("لوحة المذخر", "أوعية المخزون", "طلبات وحجز FEFO", "الائتمان والذمم"),
                                ctaLabel = "الدخول إلى نظام المذاخر",
                                isPrimary = false,
                                ctaTestTag = "eco_enter_wholesaler_preview_button",
                                onClick = onEnterWholesalerPreview,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .testTag("eco_card_wholesaler")
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            SystemPortalCard(
                                emoji = PharmaEmoji.MODULE_ADMIN,
                                icon = Icons.Outlined.LocalPharmacy,
                                title = "نظام إدارة الصيدليات",
                                subtitle = "تجزئة وصرف مباشر للمرضى",
                                statusLabel = "متاح الآن • 10 وحدات",
                                statusTone = BusinessStatusTone.SUCCESS,
                                description = "بيئة تشغيلية تفاعلية كاملة تغطي نقطة البيع، الوصفات، الأدوية، المخزون والدفعات، المشتريات، المالية، الورديات، المكتب الرقمي، والتحليلات.",
                                highlights = listOf("نقطة البيع POS", "المخزون وFEFO", "الوصفات", "المالية والورديات"),
                                ctaLabel = "الدخول إلى نظام الصيدلية",
                                isPrimary = true,
                                ctaTestTag = "eco_enter_pharmacy_button",
                                onClick = onEnterPharmacy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("eco_card_pharmacy")
                            )
                            SystemPortalCard(
                                emoji = "🏭",
                                icon = Icons.Outlined.Warehouse,
                                title = "نظام إدارة المذاخر",
                                subtitle = "توزيع دوائي B2B للصيدليات",
                                statusLabel = "متاح الآن • 5 وحدات أساسية",
                                statusTone = BusinessStatusTone.INFO,
                                description = "نواة مستقلة تضم لوحة التحكم، المنتجات والمخزون المستودعي، طلبات الصيدليات وحجز FEFO، العملاء وسقوف الائتمان، وفواتير الجملة والذمم.",
                                highlights = listOf("لوحة المذخر", "أوعية المخزون", "طلبات وحجز FEFO", "الائتمان والذمم"),
                                ctaLabel = "الدخول إلى نظام المذاخر",
                                isPrimary = false,
                                ctaTestTag = "eco_enter_wholesaler_preview_button",
                                onClick = onEnterWholesalerPreview,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("eco_card_wholesaler")
                            )
                        }
                    }

                    // Calm architectural boundary note
                    PharmaInlineBanner(
                        title = "عزل البيانات والحالة",
                        message = "يعمل كل نظام عبر مخزن مستقل تماماً (SimulationStore للصيدليات وWholesalerStore للمذاخر). يمكنك التبديل بينهما والعودة إلى هذه البوابة في أي وقت دون فقدان حالة أي منهما.",
                        tone = BusinessStatusTone.INFO
                    )

                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }

    if (showPreferencesSheet) {
        EcosystemPreferencesSheet(
            themePreference = themePreference,
            onSelectTheme = onSelectTheme,
            motionPreference = motionPreference,
            onSelectMotionPreference = onSelectMotionPreference,
            onDismiss = { showPreferencesSheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SystemPortalCard(
    emoji: String,
    icon: ImageVector,
    title: String,
    subtitle: String,
    statusLabel: String,
    statusTone: BusinessStatusTone,
    description: String,
    highlights: List<String>,
    ctaLabel: String,
    isPrimary: Boolean,
    ctaTestTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = PharmaTheme.extendedColors
    val scheme = MaterialTheme.colorScheme

    val containerColor = if (isPrimary) extended.cardSurface else extended.subtleSurface.copy(alpha = 0.65f)
    val borderColor = if (isPrimary) scheme.primary.copy(alpha = 0.30f) else extended.divider
    val iconBg = if (isPrimary) scheme.primaryContainer else extended.warningContainer.copy(alpha = 0.85f)
    val iconTint = if (isPrimary) scheme.primary else extended.onWarningContainer

    Surface(
        shape = PharmaTheme.shapes.large,
        color = containerColor,
        border = BorderStroke(if (isPrimary) 1.dp else PharmaTheme.elevation.hairlineWidth, borderColor),
        tonalElevation = if (isPrimary) PharmaTheme.elevation.card else 0.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(PharmaTheme.shapes.medium)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PharmaEmojiGlyph(emoji = emoji, size = PharmaEmoji.Size.HeaderCompact)
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            BusinessStatusChip(label = statusLabel, tone = statusTone)

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                highlights.forEach { item ->
                    Surface(
                        shape = PharmaTheme.shapes.small,
                        color = if (isPrimary) extended.subtleSurface else extended.cardSurface.copy(alpha = 0.7f),
                        border = BorderStroke(PharmaTheme.elevation.hairlineWidth, extended.divider)
                    ) {
                        Text(
                            text = item,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))

            if (isPrimary) {
                Button(
                    onClick = onClick,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(ctaTestTag)
                ) {
                    Text(ctaLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onClick,
                    shape = PharmaTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(ctaTestTag)
                ) {
                    Text(ctaLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EcosystemPreferencesSheet(
    themePreference: ThemePreference,
    onSelectTheme: (ThemePreference) -> Unit,
    motionPreference: MotionPreference,
    onSelectMotionPreference: (MotionPreference) -> Unit,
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
                .testTag("eco_preferences_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "إعدادات المظهر والحركة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق")
                }
            }

            HorizontalDivider(color = extended.divider)

            Text(
                text = "المظهر",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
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
                        label = { Text(label, maxLines = 1, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        shape = PharmaTheme.shapes.small,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = extended.divider,
                            selectedBorderColor = scheme.primary.copy(alpha = 0.35f)
                        ),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = extended.successContainer,
                            selectedLabelColor = scheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("eco_theme_pref_${pref.name}")
                    )
                }
            }

            HorizontalDivider(color = extended.divider)

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "الحركة والمؤثرات البصرية",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Text(
                    text = "تلقائي: يتبع إعدادات النظام • مخففة: يقلّل الحركات والمؤثرات.",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }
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
                        label = { Text(label, maxLines = 1, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        shape = PharmaTheme.shapes.small,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = extended.divider,
                            selectedBorderColor = scheme.primary.copy(alpha = 0.35f)
                        ),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = extended.successContainer,
                            selectedLabelColor = scheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("eco_motion_pref_${pref.name}")
                    )
                }
            }
        }
    }
}

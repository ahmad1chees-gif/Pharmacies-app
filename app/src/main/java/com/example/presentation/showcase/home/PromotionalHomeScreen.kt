package com.example.presentation.showcase.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.components.ActionNavigationCard
import com.example.core.components.BadgeTone
import com.example.core.components.DemoDataBanner
import com.example.core.components.MiniBarChartCard
import com.example.core.components.PharmaCard
import com.example.core.components.SectionExplorerCard
import com.example.core.components.SectionHeader
import com.example.core.components.SegmentedShareBar
import com.example.core.components.ShowcaseHighlightChip
import com.example.core.components.ShowcaseMetricTile
import com.example.core.components.StatusBadge
import com.example.core.components.sectionIconFor
import com.example.core.components.showcaseToneColors
import com.example.data.showcase.ShowcaseDemoDataSource
import com.example.designsystem.theme.PharmaTheme
import com.example.domain.model.ShowcaseSectionItem

@Composable
fun PromotionalHomeScreen(
    exploredSectionIds: Set<String>,
    onExploreAllSections: () -> Unit,
    onOpenSection: (String) -> Unit,
    onOpenBenefits: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PharmaTheme.spacing
    val sections = ShowcaseDemoDataSource.sections
    val featuredSections = sections.filter { it.isFeatured }
    val compactSections = sections.filterNot { it.isFeatured }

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
                .testTag("showcase_home_list"),
            contentPadding = PaddingValues(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.md
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            // 1. Editorial Hero Banner
            item {
                PromotionalHeroBanner(
                    onExploreAllSections = onExploreAllSections,
                    onOpenBenefits = onOpenBenefits
                )
            }

            // 2. Demo Snapshot KPIs
            item {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(
                        title = stringResource(R.string.showcase_home_kpi_title),
                        subtitle = stringResource(R.string.showcase_home_kpi_subtitle),
                        icon = Icons.Filled.Layers,
                        trailing = {
                            DemoDataBanner(
                                text = stringResource(R.string.demo_badge_short)
                            )
                        }
                    )

                    val kpis = ShowcaseDemoDataSource.homeDemoKpis
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        ShowcaseMetricTile(
                            metric = kpis[0],
                            modifier = Modifier.weight(1f)
                        )
                        ShowcaseMetricTile(
                            metric = kpis[1],
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        ShowcaseMetricTile(
                            metric = kpis[2],
                            modifier = Modifier.weight(1f)
                        )
                        ShowcaseMetricTile(
                            metric = kpis[3],
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Visual Demo Analytics Preview (Canvas Chart + Payment Mix)
            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val wideLayout = maxWidth >= 600.dp
                    if (wideLayout) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            MiniBarChartCard(
                                title = stringResource(R.string.showcase_chart_weekly_title),
                                subtitle = stringResource(R.string.showcase_chart_weekly_subtitle),
                                bars = ShowcaseDemoDataSource.weeklySalesDemoBars,
                                demoBadgeText = stringResource(R.string.demo_badge_short),
                                modifier = Modifier.weight(1.35f)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                SegmentedShareBar(
                                    title = stringResource(R.string.showcase_chart_payment_title),
                                    slices = ShowcaseDemoDataSource.demoPaymentMix
                                )
                                SegmentedShareBar(
                                    title = stringResource(R.string.showcase_chart_inventory_title),
                                    slices = ShowcaseDemoDataSource.demoInventoryMix
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            MiniBarChartCard(
                                title = stringResource(R.string.showcase_chart_weekly_title),
                                subtitle = stringResource(R.string.showcase_chart_weekly_subtitle),
                                bars = ShowcaseDemoDataSource.weeklySalesDemoBars,
                                demoBadgeText = stringResource(R.string.demo_badge_short)
                            )
                            SegmentedShareBar(
                                title = stringResource(R.string.showcase_chart_payment_title),
                                slices = ShowcaseDemoDataSource.demoPaymentMix
                            )
                        }
                    }
                }
            }

            // 4. Featured Modules Spotlight (visually distinct flagship preview)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(
                        title = stringResource(R.string.showcase_home_sections_title),
                        subtitle = stringResource(R.string.showcase_home_sections_subtitle),
                        icon = Icons.Filled.GridView,
                        trailing = {
                            TextButton(
                                onClick = onExploreAllSections,
                                modifier = Modifier.testTag("home_explore_all_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.showcase_action_view_all),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    )

                    featuredSections.forEach { section ->
                        SectionExplorerCard(
                            section = section,
                            isExplored = section.id in exploredSectionIds,
                            featuredStyle = true,
                            onClick = { onOpenSection(section.id) },
                            modifier = Modifier.testTag("home_featured_${section.id}")
                        )
                    }

                    // Horizontal strip for remaining 8 sections (editorial browsing, not monotonous vertical wall)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(compactSections, key = { it.id }) { section ->
                            CompactSectionTile(
                                section = section,
                                isExplored = section.id in exploredSectionIds,
                                onClick = { onOpenSection(section.id) }
                            )
                        }
                    }
                }
            }

            // 5. Core Advantages Strip
            item {
                CoreAdvantagesCard()
            }

            // 6. Quick Shortcuts to Benefits & About
            item {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    ActionNavigationCard(
                        title = stringResource(R.string.showcase_shortcut_benefits_title),
                        subtitle = stringResource(R.string.showcase_shortcut_benefits_subtitle),
                        icon = Icons.Filled.WorkspacePremium,
                        trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        onClick = onOpenBenefits,
                        modifier = Modifier.testTag("home_shortcut_benefits")
                    )
                    ActionNavigationCard(
                        title = stringResource(R.string.showcase_shortcut_about_title),
                        subtitle = stringResource(R.string.showcase_shortcut_about_subtitle),
                        icon = Icons.Filled.Info,
                        trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        onClick = onOpenAbout,
                        modifier = Modifier.testTag("home_shortcut_about")
                    )
                }
            }

            // 7. Honest Showcase Notice
            item {
                PharmaCard(
                    containerColor = PharmaTheme.extendedColors.subtleSurface,
                    borderColor = PharmaTheme.extendedColors.divider
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.showcase_disclaimer_banner),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(spacing.xs))
            }
        }
    }
}

@Composable
private fun PromotionalHeroBanner(
    onExploreAllSections: () -> Unit,
    onOpenBenefits: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_hero_card"),
        shape = MaterialTheme.shapes.extraLarge,
        color = scheme.primary,
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.2f)),
        tonalElevation = 0.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Bundled local hero image with graceful emerald scrim
            Image(
                painter = painterResource(id = R.drawable.img_pharma_hero),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                alpha = 0.22f,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                scheme.primary.copy(alpha = 0.90f),
                                scheme.primary.copy(alpha = 0.96f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(PharmaTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatusBadge(
                        label = stringResource(R.string.showcase_edition_badge),
                        tone = BadgeTone.SUCCESS
                    )
                    Text(
                        text = stringResource(R.string.showcase_demo_tag_hero),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onPrimary.copy(alpha = 0.88f)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = scheme.onPrimary
                    )
                    Text(
                        text = stringResource(R.string.showcase_hero_headline),
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onPrimary
                    )
                    Text(
                        text = stringResource(R.string.showcase_hero_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onPrimary.copy(alpha = 0.90f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ShowcaseHighlightChip(
                        label = stringResource(R.string.home_offline_pill),
                        icon = Icons.Filled.CloudOff,
                        containerColor = scheme.onPrimary.copy(alpha = 0.16f),
                        contentColor = scheme.onPrimary
                    )
                    ShowcaseHighlightChip(
                        label = stringResource(R.string.home_rtl_pill),
                        icon = Icons.Filled.Translate,
                        containerColor = scheme.onPrimary.copy(alpha = 0.16f),
                        contentColor = scheme.onPrimary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onExploreAllSections,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_hero_explore_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.onPrimary,
                            contentColor = scheme.primary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GridView,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.showcase_hero_cta_explore),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenBenefits,
                        modifier = Modifier.testTag("home_hero_benefits_button"),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, scheme.onPrimary.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.onPrimary),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.showcase_hero_cta_benefits),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSectionTile(
    section: ShowcaseSectionItem,
    isExplored: Boolean,
    onClick: () -> Unit
) {
    val (container, accent) = showcaseToneColors(section.accentTone)
    Surface(
        onClick = onClick,
        modifier = Modifier
            .width(196.dp)
            .testTag("home_compact_${section.id}"),
        shape = MaterialTheme.shapes.large,
        color = PharmaTheme.extendedColors.cardSurface,
        border = BorderStroke(1.dp, PharmaTheme.extendedColors.divider),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = sectionIconFor(section.id),
                        contentDescription = section.titleAr,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = section.number.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = section.titleAr,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = section.subtitleAr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isExplored) {
                    stringResource(R.string.explorer_status_visited)
                } else {
                    section.plannedPhaseLabel
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (isExplored) MaterialTheme.colorScheme.primary else accent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun CoreAdvantagesCard() {
    val extended = PharmaTheme.extendedColors
    val advantages = listOf(
        Triple(Icons.Filled.CloudOff, stringResource(R.string.adv_offline_title), stringResource(R.string.adv_offline_desc)),
        Triple(Icons.Filled.Inventory2, stringResource(R.string.adv_batches_title), stringResource(R.string.adv_batches_desc)),
        Triple(Icons.Filled.Security, stringResource(R.string.adv_clarity_title), stringResource(R.string.adv_clarity_desc)),
        Triple(Icons.Filled.Translate, stringResource(R.string.adv_rtl_title), stringResource(R.string.adv_rtl_desc))
    )

    PharmaCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = extended.cardSurface
    ) {
        SectionHeader(
            title = stringResource(R.string.showcase_home_advantages_title),
            subtitle = stringResource(R.string.showcase_home_advantages_subtitle),
            icon = Icons.Filled.Security
        )
        Spacer(modifier = Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            advantages.forEach { (icon, title, desc) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(extended.successContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
